package quina.gerador;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import quinas.analysis.DepthFirstAdapter;
import quinas.node.*;

/**
 * Gerador de codigo alvo em Haskell para a linguagem Quinas
 * Deve ser executado somente apos a validacao pelo AnalisadorSemantico.
 */
public class GeradorHaskell extends DepthFirstAdapter {

	/**
	 * controlam o estado da classe
	 * */
	private final Map<Node, String> codigo = new HashMap<>(); // salva o código equivalente na linguagem alvo
	// funciona como um acumulador da string que no fim da execução será o código na linguagem alvo
	private final StringBuilder saida = new StringBuilder();  
	// guarda a referência para a ADecFuncao marcada com ++, para que o emitirMain saiba qual função chamar
	private ADecFuncao funcaoEntrada = null;

	public String getCodigo() {
		return saida.toString();
	}

	/* Função utilizada para traduzir os tipos primitivos da linguagem quinas
	 * para os 2 tipos "equivalentes" em haskell (Double, Bool)
	 * conversão: 	ANumeroTipo -> Double
	 * 				ABooleanoTipo -> Bool
	 */
	private String gerarTipoPrimitivo(PTipo tipo) {
		return (tipo instanceof ANumeroTipo) ? "Double" : "Bool";
	}

	private String gerarAssinaturaTipo(List<PParam> params, PTipo retorno) {
		if (params.isEmpty()) {
			return gerarTipoPrimitivo(retorno);
		}
		List<String> partes = new ArrayList<>();
		for (PParam p : params) {
			if (p instanceof ADefParamIdParam) {
				partes.add(gerarTipoPrimitivo(((ADefParamIdParam) p).getTipo()));
			} else if (p instanceof ADefParamFuncaoParam) {
				ADefParamFuncaoParam pFunc = (ADefParamFuncaoParam) p;
				String ass = gerarAssinaturaTipo(pFunc.getParametros(), pFunc.getTipo());
				if (pFunc.getParametros().isEmpty()) {
					partes.add(ass);
				} else {
					partes.add("(" + ass + ")");
				}
			}
		}
		partes.add(gerarTipoPrimitivo(retorno));
		return String.join(" -> ", partes);
	}

	private void emitirPreambulo() {
		saida.append("module Main where\n\n");
		saida.append("import System.IO (hFlush, stdout)\n\n");

		saida.append("-- Funcoes matematicas predefinidas da linguagem Quinas\n");
		saida.append("fn_Seno :: Double -> Double\n");
		saida.append("fn_Seno x = sin x\n\n");

		saida.append("fn_Cosseno :: Double -> Double\n");
		saida.append("fn_Cosseno x = cos x\n\n");

		saida.append("fn_Tangente :: Double -> Double\n");
		saida.append("fn_Tangente x = tan x\n\n");

		saida.append("fn_Logaritmo :: Double -> Double\n");
		saida.append("fn_Logaritmo x = logBase 10 x\n\n");

		saida.append("-- Operadores auxiliares de divisao inteira e resto\n");
		saida.append("divInt :: Double -> Double -> Double\n");
		saida.append("divInt a b = fromIntegral (quot (truncate a :: Integer) (truncate b :: Integer))\n\n");

		saida.append("restoInt :: Double -> Double -> Double\n");
		saida.append("restoInt a b = fromIntegral (rem (truncate a :: Integer) (truncate b :: Integer))\n\n");

		saida.append("-- Auxiliares de entrada e saida no console\n");
		saida.append("lerNumero :: String -> IO Double\n");
		saida.append("lerNumero nome = do\n");
		saida.append("  putStr (nome ++ \" (numero): \")\n");
		saida.append("  hFlush stdout\n");
		saida.append("  linha <- getLine\n");
		saida.append("  return (read (map (\\c -> if c == ',' then '.' else c) linha) :: Double)\n\n");

		saida.append("lerBooleano :: String -> IO Bool\n");
		saida.append("lerBooleano nome = do\n");
		saida.append("  putStr (nome ++ \" (booleano V/F): \")\n");
		saida.append("  hFlush stdout\n");
		saida.append("  linha <- getLine\n");
		saida.append("  return (linha == \"V\" || linha == \"v\" || linha == \"True\")\n\n");

		saida.append("formatarBooleano :: Bool -> String\n");
		saida.append("formatarBooleano True = \"V\"\n");
		saida.append("formatarBooleano False = \"F\"\n\n");

		saida.append("-- Funcoes traduzidas do programa Quinas\n");
	}

	private void emitirMain() {
		if (funcaoEntrada == null) {
			return;
		}

		// Foi necessário criar um prê-ambulo por conta das palavras reservadas do haskell
		// para não gerar conflito entre os IDs do código fonte em quinas e identificadores da linguagem alvo
		String nomeFn = "fn_" + funcaoEntrada.getIdfuncao().getText().trim();
		List<PParam> params = funcaoEntrada.getParametros();
		boolean retornaBool = (funcaoEntrada.getTipo() instanceof ABooleanoTipo);

		saida.append("-- Ponto de entrada (++)\n");
		saida.append("main :: IO ()\n");

		if (params.isEmpty()) {
			if (retornaBool) {
				saida.append("main = putStrLn (formatarBooleano ").append(nomeFn).append(")\n");
			} else {
				saida.append("main = print ").append(nomeFn).append("\n");
			}
			return;
		}

		saida.append("main = do\n");
		List<String> argsMain = new ArrayList<>();
		for (PParam p : params) {
			if (p instanceof ADefParamFuncaoParam) {
				throw new RuntimeException(
						"Erro na Geracao de Codigo: a funcao de entrada '++' nao pode receber funcoes como parametro via console.");
			}
			ADefParamIdParam pid = (ADefParamIdParam) p;
			String nomeParam = pid.getId().getText().trim();
			String varArg = "arg_" + nomeParam;
			argsMain.add(varArg);

			if (pid.getTipo() instanceof ABooleanoTipo) {
				saida.append("  ").append(varArg).append(" <- lerBooleano \"").append(nomeParam).append("\"\n");
			} else {
				saida.append("  ").append(varArg).append(" <- lerNumero \"").append(nomeParam).append("\"\n");
			}
		}

		String chamada = "(" + nomeFn + " " + String.join(" ", argsMain) + ")";
		if (retornaBool) {
			saida.append("  putStrLn (formatarBooleano ").append(chamada).append(")\n");
		} else {
			saida.append("  print ").append(chamada).append("\n");
		}
	}

	@Override
	public void inAPrograma(APrograma node) {
		emitirPreambulo();
	}

	@Override
	public void outAPrograma(APrograma node) {
		emitirMain();
	}

	@Override
	public void outADecFuncao(ADecFuncao node) {
		if (node.getInicio() != null) {
			funcaoEntrada = node;
		}

		/*
		 *  A utilização do prefixo fn_ garante que os novos identificadores criados
		 *  comecem com uma letra minúscula e não ocorra colisão com identificadores da linguagem 
		 */
		String nomeFn = "fn_" + node.getIdfuncao().getText().trim();
		String tipoAssinatura = gerarAssinaturaTipo(node.getParametros(), node.getTipo());

		saida.append(nomeFn).append(" :: ").append(tipoAssinatura).append("\n");
		saida.append(nomeFn);

		for (PParam p : node.getParametros()) {
			if (p instanceof ADefParamIdParam) {
				ADefParamIdParam pid = (ADefParamIdParam) p;
				if (pid.getId() != null) {
					saida.append(" var_").append(pid.getId().getText().trim());
				}
			} else if (p instanceof ADefParamFuncaoParam) {
				ADefParamFuncaoParam pFunc = (ADefParamFuncaoParam) p;
				saida.append(" fn_").append(pFunc.getIdfuncao().getText().trim());
			}
		}

		saida.append(" = ").append(codigo.get(node.getCorpo())).append("\n\n");
	}

	@Override
	public void outAInteiroExp(AInteiroExp n) {
		String txt = n.getNumeralInt().getText().trim();
		if (txt.startsWith("0b") || txt.startsWith("0B")) {
			long valor = Long.parseLong(txt.substring(2), 2);
			codigo.put(n, valor + ".0");
		} else {
			codigo.put(n, txt + ".0");
		}
	}

	@Override
	public void outARealExp(ARealExp n) {
		String txt = n.getNumeralReal().getText().trim().replace(',', '.');
		codigo.put(n, txt);
	}

	@Override
	public void outAVerdadeiroExp(AVerdadeiroExp n) {
		codigo.put(n, "True");
	}

	@Override
	public void outAFalsoExp(AFalsoExp n) {
		codigo.put(n, "False");
	}

	@Override
	public void outAIdExp(AIdExp n) {
		codigo.put(n, "var_" + n.getId().getText().trim());
	}

	@Override
	public void outAIdconstExp(AIdconstExp n) {
		codigo.put(n, "const_" + n.getIdconst().getText().trim());
	}

	@Override
	public void outAFuncaoRefExp(AFuncaoRefExp n) {
		codigo.put(n, "fn_" + n.getIdfuncao().getText().trim());
	}

	@Override
	public void outASomaExp(ASomaExp n) {
		codigo.put(n, "(" + codigo.get(n.getEsq()) + " + " + codigo.get(n.getDir()) + ")");
	}

	@Override
	public void outASubtracaoExp(ASubtracaoExp n) {
		codigo.put(n, "(" + codigo.get(n.getEsq()) + " - " + codigo.get(n.getDir()) + ")");
	}

	@Override
	public void outAMultiplicacaoExp(AMultiplicacaoExp n) {
		codigo.put(n, "(" + codigo.get(n.getEsq()) + " * " + codigo.get(n.getDir()) + ")");
	}

	@Override
	public void outADivisaoRealExp(ADivisaoRealExp n) {
		codigo.put(n, "(" + codigo.get(n.getEsq()) + " / " + codigo.get(n.getDir()) + ")");
	}

	@Override
	public void outADivisaoInteiraExp(ADivisaoInteiraExp n) {
		codigo.put(n, "(divInt (" + codigo.get(n.getEsq()) + ") (" + codigo.get(n.getDir()) + "))");
	}

	@Override
	public void outARestoExp(ARestoExp n) {
		codigo.put(n, "(restoInt (" + codigo.get(n.getEsq()) + ") (" + codigo.get(n.getDir()) + "))");
	}

	@Override
	public void outAPotenciaExp(APotenciaExp n) {
		codigo.put(n, "(" + codigo.get(n.getEsq()) + " ** " + codigo.get(n.getDir()) + ")");
	}

	@Override
	public void outAOuExp(AOuExp n) {
		codigo.put(n, "(" + codigo.get(n.getEsq()) + " || " + codigo.get(n.getDir()) + ")");
	}

	@Override
	public void outAEExp(AEExp n) {
		codigo.put(n, "(" + codigo.get(n.getEsq()) + " && " + codigo.get(n.getDir()) + ")");
	}

	@Override
	public void outAMaiorQueExp(AMaiorQueExp n) {
		codigo.put(n, "(" + codigo.get(n.getEsq()) + " > " + codigo.get(n.getDir()) + ")");
	}

	@Override
	public void outAMenorQueExp(AMenorQueExp n) {
		codigo.put(n, "(" + codigo.get(n.getEsq()) + " < " + codigo.get(n.getDir()) + ")");
	}

	@Override
	public void outAIgualExp(AIgualExp n) {
		codigo.put(n, "(" + codigo.get(n.getEsq()) + " == " + codigo.get(n.getDir()) + ")");
	}

	@Override
	public void outANegativoExp(ANegativoExp n) {
		codigo.put(n, "(negate (" + codigo.get(n.getExp()) + "))");
	}

	@Override
	public void outANegacaoExp(ANegacaoExp n) {
		codigo.put(n, "(not (" + codigo.get(n.getExp()) + "))");
	}

	@Override
	public void outAChamadaExp(AChamadaExp n) {
		String nomeFn = "fn_" + n.getIdfuncao().getText().trim();
		if (n.getArgs().isEmpty()) {
			codigo.put(n, nomeFn);
			return;
		}
		StringBuilder sb = new StringBuilder("(").append(nomeFn);
		for (PExp arg : n.getArgs()) {
			sb.append(" (").append(codigo.get(arg)).append(")");
		}
		sb.append(")");
		codigo.put(n, sb.toString());
	}

	@Override
	public void outABlocoExp(ABlocoExp n) {
		StringBuilder prefixo = new StringBuilder();
		int fechamentos = 0;
		for (PDefConst obj : n.getConstantes()) {
			ADefConst def = (ADefConst) obj;
			String nomeConst = "const_" + def.getIdconst().getText().trim();
			String tipoHs = gerarTipoPrimitivo(def.getTipo());
			String valorHs = codigo.get(def.getValor());
			prefixo.append("(let ").append(nomeConst)
					.append(" = (").append(valorHs).append(" :: ").append(tipoHs)
					.append(") in ");
			fechamentos++;
		}
		prefixo.append(codigo.get(n.getCorpo()));
		for (int i = 0; i < fechamentos; i++) {
			prefixo.append(")");
		}
		codigo.put(n, prefixo.toString());
	}

	@Override
	public void outAGuardaExp(AGuardaExp n) {
		StringBuilder sb = new StringBuilder("(");
		for (PExpGuarda obj : n.getCasos()) {
			AExpGuarda caso = (AExpGuarda) obj;
			sb.append("if ").append(codigo.get(caso.getCondicao()))
					.append(" then ").append(codigo.get(caso.getResultado()))
					.append(" else ");
		}
		sb.append(codigo.get(n.getPadrao())).append(")");
		codigo.put(n, sb.toString());
	}
}
