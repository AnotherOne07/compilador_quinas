package quina.semantico;

import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Stack;

import quinas.analysis.DepthFirstAdapter;
import quinas.node.*;

public class AnalisadorSemantico extends DepthFirstAdapter {

	private final Stack<TabelaSimbolos> pilhaEscopos = new Stack<>();
	private final Map<Node, Tipo> tipos = new HashMap<>();
	private final List<String> erros = new ArrayList<>();
	private int contadorBlocos = 0;

	public AnalisadorSemantico() {
		TabelaSimbolos global = new TabelaSimbolos("GLOBAL", null);
		TipoFuncao assinaturaPadrao = new TipoFuncao(Tipo.REAL, List.of(Tipo.NUMERO));
		for (String fn : List.of("Seno", "Cosseno", "Tangente", "Logaritmo")) {
			global.inserir(new Simbolo(fn, Simbolo.Categoria.FUNCAO, assinaturaPadrao, true, true, 0, 0));
		}
		pilhaEscopos.push(global);
	}

	public List<String> getErros() {
		return Collections.unmodifiableList(erros);
	}

	public boolean temErros() {
		return !erros.isEmpty();
	}

	private void abrirEscopo(String nome) {
		pilhaEscopos.push(new TabelaSimbolos(nome, pilhaEscopos.peek()));
	}

	private void fecharEscopo() {
		pilhaEscopos.peek().imprimir(new PrintWriter(System.out, true));
		pilhaEscopos.pop();
	}

	private void erro(Token tok, String msg) {
		String pos = (tok != null) ? "[Linha " + tok.getLine() + ", Coluna " + tok.getPos() + "] " : "";
		erros.add("Erro Semantico: " + pos + msg);
	}

	private Token primeiroToken(Node node) {
		if (node == null) {
			return null;
		}
		if (node instanceof Token) {
			return (node instanceof EOF) ? null : (Token) node;
		}
		final Token[] encontrado = new Token[1];
		node.apply(new DepthFirstAdapter() {
			@Override
			public void defaultCase(Node n) {
				if (encontrado[0] == null && n instanceof Token && !(n instanceof EOF)) {
					encontrado[0] = (Token) n;
				}
			}
		});
		return encontrado[0];
	}

	private Tipo converterTipo(PTipo node) {
		return (node instanceof ANumeroTipo) ? Tipo.NUMERO : Tipo.BOOLEANO;
	}

	private TipoFuncao extrairAssinatura(ADefParamFuncaoParam pFunc) {
		List<Tipo> params = new ArrayList<>();
		for (PParam p : pFunc.getParametros()) {
			if (p instanceof ADefParamIdParam) {
				params.add(converterTipo(((ADefParamIdParam) p).getTipo()));
			} else if (p instanceof ADefParamFuncaoParam) {
				params.add(extrairAssinatura((ADefParamFuncaoParam) p));
			}
		}
		return new TipoFuncao(converterTipo(pFunc.getTipo()), params);
	}

	private TipoFuncao extrairTipoFuncao(ADecFuncao dec) {
		List<Tipo> params = new ArrayList<>();
		for (PParam p : dec.getParametros()) {
			if (p instanceof ADefParamIdParam) {
				params.add(converterTipo(((ADefParamIdParam) p).getTipo()));
			} else if (p instanceof ADefParamFuncaoParam) {
				params.add(extrairAssinatura((ADefParamFuncaoParam) p));
			}
		}
		return new TipoFuncao(converterTipo(dec.getTipo()), params);
	}

	@Override
	public void caseAPrograma(APrograma node) {
		int pontosEntrada = 0;

		// Primeira passada: registra funcoes globais e valida ponto de entrada (++)
		for (PDecFuncao obj : node.getDecFuncao()) {
			ADecFuncao dec = (ADecFuncao) obj;
			TIdfuncao tok = dec.getIdfuncao();
			String nome = tok.getText().trim();

			if (dec.getInicio() != null && ++pontosEntrada > 1) {
				erro(dec.getInicio(), "Mais de uma funcao marcada com '++' ('" + nome + "').");
			}

			Simbolo sim = new Simbolo(nome, Simbolo.Categoria.FUNCAO,
					extrairTipoFuncao(dec), true, false, tok.getLine(), tok.getPos());
			if (!pilhaEscopos.peek().inserir(sim)) {
				erro(tok, "Funcao '" + nome + "' redeclarada ou em conflito com funcao predefinida.");
			}
		}

		if (pontosEntrada == 0) {
			erro(null, "Programa nao possui funcao marcada como ponto de entrada '++'.");
		}

		// Segunda passada: valida o corpo de cada funcao
		for (PDecFuncao obj : node.getDecFuncao()) {
			obj.apply(this);
		}

		pilhaEscopos.peek().imprimir(new PrintWriter(System.out, true));

		if (!erros.isEmpty()) {
			throw new RuntimeException(String.join("\n", erros));
		}
	}

	@Override
	public void caseADecFuncao(ADecFuncao node) {
		String nomeFunc = node.getIdfuncao().getText().trim();
		Tipo retornoEsperado = converterTipo(node.getTipo());
		abrirEscopo("FUNCAO " + nomeFunc);

		for (PParam p : node.getParametros()) {
			if (p instanceof ADefParamIdParam) {
				ADefParamIdParam pid = (ADefParamIdParam) p;
				TId tok = pid.getId();
				if (tok != null) {
					Simbolo sim = new Simbolo(tok.getText().trim(), Simbolo.Categoria.PARAMETRO,
							converterTipo(pid.getTipo()), true, false, tok.getLine(), tok.getPos());
					if (!pilhaEscopos.peek().inserir(sim)) {
						erro(tok, "Parametro '" + sim.getNome() + "' redeclarado em '" + nomeFunc + "'.");
					}
				}
			} else if (p instanceof ADefParamFuncaoParam) {
				ADefParamFuncaoParam pFunc = (ADefParamFuncaoParam) p;
				TIdfuncao tok = pFunc.getIdfuncao();
				Simbolo sim = new Simbolo(tok.getText().trim(), Simbolo.Categoria.PARAMETRO,
						extrairAssinatura(pFunc), true, false, tok.getLine(), tok.getPos());
				if (!pilhaEscopos.peek().inserir(sim)) {
					erro(tok, "Parametro de funcao '" + sim.getNome() + "' redeclarado em '" + nomeFunc + "'.");
				}
			}
		}

		node.getCorpo().apply(this);
		Tipo tipoCorpo = tipos.getOrDefault(node.getCorpo(), Tipo.ERRO);
		if (!retornoEsperado.compativelCom(tipoCorpo)) {
			erro(node.getIdfuncao(), "Retorno incompativel em '" + nomeFunc
					+ "': esperado '" + retornoEsperado + "', encontrado '" + tipoCorpo + "'.");
		}
		fecharEscopo();
	}

	@Override
	public void caseABlocoExp(ABlocoExp node) {
		abrirEscopo("BLOCO_" + (++contadorBlocos));

		for (PDefConst obj : node.getConstantes()) {
			ADefConst def = (ADefConst) obj;
			TIdconst tok = def.getIdconst();
			String nome = tok.getText().trim();
			Tipo tipoDecl = converterTipo(def.getTipo());

			boolean redeclarada = (pilhaEscopos.peek().buscarLocal(nome) != null);
			Simbolo sim = null;
			if (redeclarada) {
				erro(tok, "Constante '" + nome + "' redeclarada no mesmo bloco.");
			} else {
				// Registra como declarada mas ainda nao inicializada para impedir autorreferencia
				sim = new Simbolo(nome, Simbolo.Categoria.CONSTANTE,
						tipoDecl, false, false, tok.getLine(), tok.getPos());
				pilhaEscopos.peek().inserir(sim);
			}

			def.getValor().apply(this);
			Tipo tipoVal = tipos.getOrDefault(def.getValor(), Tipo.ERRO);
			if (!tipoDecl.compativelCom(tipoVal)) {
				erro(tok, "Tipo incompativel na constante '" + nome
						+ "': esperado '" + tipoDecl + "', encontrado '" + tipoVal + "'.");
			}

			if (sim != null) {
				sim.setInicializado(true);
			}
		}

		node.getCorpo().apply(this);
		tipos.put(node, tipos.getOrDefault(node.getCorpo(), Tipo.ERRO));
		fecharEscopo();
	}

	@Override
	public void caseAGuardaExp(AGuardaExp node) {
		Tipo tipoFinal = null;

		for (PExpGuarda obj : node.getCasos()) {
			AExpGuarda caso = (AExpGuarda) obj;
			caso.getCondicao().apply(this);
			Tipo tipoCond = tipos.getOrDefault(caso.getCondicao(), Tipo.ERRO);
			if (tipoCond != Tipo.ERRO && tipoCond != Tipo.BOOLEANO) {
				erro(primeiroToken(caso.getCondicao()),
						"Condicao da guarda deve ser do tipo 'booleano', encontrado '" + tipoCond + "'.");
			}

			caso.getResultado().apply(this);
			tipoFinal = unificarRamo(tipoFinal, tipos.getOrDefault(caso.getResultado(), Tipo.ERRO), caso.getResultado());
		}

		node.getPadrao().apply(this);
		tipos.put(node, unificarRamo(tipoFinal, tipos.getOrDefault(node.getPadrao(), Tipo.ERRO), node.getPadrao()));
	}

	private Tipo unificarRamo(Tipo acumulado, Tipo atual, Node noAtual) {
		if (acumulado == null) {
			return atual;
		}
		if (acumulado == Tipo.ERRO || atual == Tipo.ERRO) {
			return Tipo.ERRO;
		}
		if (acumulado.ehNumerico() && atual.ehNumerico()) {
			return Tipo.promoverNumerico(acumulado, atual);
		}
		if (acumulado.compativelCom(atual)) {
			return acumulado;
		}
		erro(primeiroToken(noAtual), "Ramos da guarda com tipos incompativeis: '" + acumulado + "' e '" + atual + "'.");
		return Tipo.ERRO;
	}

	@Override
	public void caseAChamadaExp(AChamadaExp node) {
		TIdfuncao tok = node.getIdfuncao();
		String nome = tok.getText().trim();
		Simbolo sim = pilhaEscopos.peek().buscar(nome);
		List<PExp> args = node.getArgs();

		if (sim == null || !(sim.getTipo() instanceof TipoFuncao)) {
			erro(tok, "Funcao '" + nome + "' nao declarada.");
			for (PExp arg : args) {
				arg.apply(this);
			}
			tipos.put(node, Tipo.ERRO);
			return;
		}

		TipoFuncao tf = (TipoFuncao) sim.getTipo();
		if (args.size() != tf.getTiposParametros().size()) {
			erro(tok, "Numero incorreto de argumentos para '" + sim.getNome()
					+ "': esperado " + tf.getTiposParametros().size() + ", encontrado " + args.size() + ".");
			for (PExp arg : args) {
				arg.apply(this);
			}
			tipos.put(node, tf.getTipoRetorno());
			return;
		}

		for (int i = 0; i < args.size(); i++) {
			PExp arg = args.get(i);
			arg.apply(this);
			Tipo esperado = tf.getTiposParametros().get(i);
			Tipo fornecido = tipos.getOrDefault(arg, Tipo.ERRO);

			if (!esperado.compativelCom(fornecido)) {
				erro(primeiroToken(arg), "Argumento " + (i + 1) + " incompativel em '" + sim.getNome()
						+ "': esperado '" + esperado + "', encontrado '" + fornecido + "'.");
			}
		}

		tipos.put(node, tf.getTipoRetorno());
	}

	@Override
	public void outAInteiroExp(AInteiroExp n) {
		tipos.put(n, Tipo.INTEIRO);
	}

	@Override
	public void outARealExp(ARealExp n) {
		tipos.put(n, Tipo.REAL);
	}

	@Override
	public void outAVerdadeiroExp(AVerdadeiroExp n) {
		tipos.put(n, Tipo.BOOLEANO);
	}

	@Override
	public void outAFalsoExp(AFalsoExp n) {
		tipos.put(n, Tipo.BOOLEANO);
	}

	@Override
	public void outAIdExp(AIdExp n) {
		String nome = n.getId().getText().trim();
		Simbolo s = pilhaEscopos.peek().buscar(nome);
		if (s == null) {
			erro(n.getId(), "Identificador '" + nome + "' nao declarado.");
			tipos.put(n, Tipo.ERRO);
		} else if (!s.isInicializado()) {
			erro(n.getId(), "Identificador '" + nome + "' utilizado antes de ser inicializado.");
			tipos.put(n, Tipo.ERRO);
		} else {
			tipos.put(n, s.getTipo());
		}
	}

	@Override
	public void outAIdconstExp(AIdconstExp n) {
		String nome = n.getIdconst().getText().trim();
		Simbolo s = pilhaEscopos.peek().buscar(nome);
		if (s == null) {
			erro(n.getIdconst(), "Constante '" + nome + "' nao declarada.");
			tipos.put(n, Tipo.ERRO);
		} else if (!s.isInicializado()) {
			erro(n.getIdconst(), "Constante '" + nome + "' utilizada antes de ser inicializada.");
			tipos.put(n, Tipo.ERRO);
		} else {
			tipos.put(n, s.getTipo());
		}
	}

	@Override
	public void outAFuncaoRefExp(AFuncaoRefExp n) {
		String nome = n.getIdfuncao().getText().trim();
		Simbolo s = pilhaEscopos.peek().buscar(nome);
		if (s == null || !(s.getTipo() instanceof TipoFuncao)) {
			erro(n.getIdfuncao(), "Funcao '" + nome + "' nao declarada.");
			tipos.put(n, Tipo.ERRO);
		} else {
			tipos.put(n, s.getTipo());
		}
	}

	private void checarArit(Node n, PExp esq, PExp dir, String op, Tipo fixo) {
		Tipo t1 = tipos.getOrDefault(esq, Tipo.ERRO);
		Tipo t2 = tipos.getOrDefault(dir, Tipo.ERRO);
		if (t1 == Tipo.ERRO || t2 == Tipo.ERRO) {
			tipos.put(n, fixo != null ? fixo : Tipo.ERRO);
			return;
		}
		if (!t1.ehNumerico() || !t2.ehNumerico()) {
			erro(primeiroToken(n), "Operador '" + op + "' exige operandos numericos (encontrado '" + t1 + "' e '" + t2 + "').");
			tipos.put(n, Tipo.ERRO);
			return;
		}
		tipos.put(n, fixo != null ? fixo : Tipo.promoverNumerico(t1, t2));
	}

	private void checarBool(Node n, PExp esq, PExp dir, String op) {
		Tipo t1 = tipos.getOrDefault(esq, Tipo.ERRO);
		Tipo t2 = tipos.getOrDefault(dir, Tipo.ERRO);
		if (t1 == Tipo.ERRO || t2 == Tipo.ERRO) {
			tipos.put(n, Tipo.BOOLEANO);
			return;
		}
		if (t1 != Tipo.BOOLEANO || t2 != Tipo.BOOLEANO) {
			erro(primeiroToken(n), "Operador '" + op + "' exige operandos booleanos (encontrado '" + t1 + "' e '" + t2 + "').");
		}
		tipos.put(n, Tipo.BOOLEANO);
	}

	private void checarRel(Node n, PExp esq, PExp dir, String op) {
		Tipo t1 = tipos.getOrDefault(esq, Tipo.ERRO);
		Tipo t2 = tipos.getOrDefault(dir, Tipo.ERRO);
		if (t1 == Tipo.ERRO || t2 == Tipo.ERRO) {
			tipos.put(n, Tipo.BOOLEANO);
			return;
		}
		if (!t1.ehNumerico() || !t2.ehNumerico()) {
			erro(primeiroToken(n), "Operador '" + op + "' exige operandos numericos (encontrado '" + t1 + "' e '" + t2 + "').");
		}
		tipos.put(n, Tipo.BOOLEANO);
	}

	@Override public void outASomaExp(ASomaExp n) { checarArit(n, n.getEsq(), n.getDir(), "+", null); }
	@Override public void outASubtracaoExp(ASubtracaoExp n) { checarArit(n, n.getEsq(), n.getDir(), "-", null); }
	@Override public void outAMultiplicacaoExp(AMultiplicacaoExp n) { checarArit(n, n.getEsq(), n.getDir(), ".", null); }
	@Override public void outAPotenciaExp(APotenciaExp n) { checarArit(n, n.getEsq(), n.getDir(), "\u00b4", null); }
	@Override public void outADivisaoRealExp(ADivisaoRealExp n) { checarArit(n, n.getEsq(), n.getDir(), "/", Tipo.REAL); }
	@Override public void outADivisaoInteiraExp(ADivisaoInteiraExp n) { checarArit(n, n.getEsq(), n.getDir(), "//", Tipo.INTEIRO); }
	@Override public void outARestoExp(ARestoExp n) { checarArit(n, n.getEsq(), n.getDir(), "\\", Tipo.INTEIRO); }
	@Override public void outAOuExp(AOuExp n) { checarBool(n, n.getEsq(), n.getDir(), "v"); }
	@Override public void outAEExp(AEExp n) { checarBool(n, n.getEsq(), n.getDir(), "^"); }
	@Override public void outAMaiorQueExp(AMaiorQueExp n) { checarRel(n, n.getEsq(), n.getDir(), ">>"); }
	@Override public void outAMenorQueExp(AMenorQueExp n) { checarRel(n, n.getEsq(), n.getDir(), "<<"); }

	@Override
	public void outAIgualExp(AIgualExp n) {
		Tipo t1 = tipos.getOrDefault(n.getEsq(), Tipo.ERRO);
		Tipo t2 = tipos.getOrDefault(n.getDir(), Tipo.ERRO);
		if (t1 != Tipo.ERRO && t2 != Tipo.ERRO && !t1.compativelCom(t2)) {
			erro(primeiroToken(n), "Operador '==' exige operandos compativeis (encontrado '" + t1 + "' e '" + t2 + "').");
		}
		tipos.put(n, Tipo.BOOLEANO);
	}

	@Override
	public void outANegativoExp(ANegativoExp n) {
		Tipo t = tipos.getOrDefault(n.getExp(), Tipo.ERRO);
		if (t == Tipo.ERRO) {
			tipos.put(n, Tipo.ERRO);
			return;
		}
		if (!t.ehNumerico()) {
			erro(primeiroToken(n), "Operador unario '-' exige operando numerico (encontrado '" + t + "').");
			tipos.put(n, Tipo.ERRO);
			return;
		}
		tipos.put(n, t);
	}

	@Override
	public void outANegacaoExp(ANegacaoExp n) {
		Tipo t = tipos.getOrDefault(n.getExp(), Tipo.ERRO);
		if (t != Tipo.ERRO && t != Tipo.BOOLEANO) {
			erro(primeiroToken(n), "Operador unario '\u00ac' exige operando booleano (encontrado '" + t + "').");
		}
		tipos.put(n, Tipo.BOOLEANO);
	}
}
