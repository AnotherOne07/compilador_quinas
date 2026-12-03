package quina.semantico;

import java.util.*;
import quinas.analysis.DepthFirstAdapter;
import quinas.node.*;

public class AnalisadorSemantico extends DepthFirstAdapter{

	private final Stack<TabelaSimbolos> pilhaEscopos = new Stack<>();
	private final Map<Node, Tipo> tipos = new HashMap<>();

	public AnalisadorSemantico(){
		TabelaSimbolos global = new TabelaSimbolos("GLOBAL", null);
		TipoFuncao assinaturaPadrao = new TipoFuncao(Tipo.REAL, List.of(Tipo.NUMERO));
		for(String fn : List.of("Seno", "Cosseno", "Tangente", "Logaritmo")){
			global.inserir(new Simbolo(fn, Simbolo.Categoria.FUNCAO, assinaturaPadrao, true, true, 0, 0));
		}
		pilhaEscopos.push(global);
	}

	private void abrirEscopo(String nome){
		pilhaEscopos.push(new TabelaSimbolos(nome, pilhaEscopos.peek()));
	}

	private void fecharEscopo(){
		pilhaEscopos.peek().imprimir(new java.io.PrintWriter(System.out, true));
		pilhaEscopos.pop(); // Descarta o escopo ao sair do bloco ou da função
	}

	private void erro(Token tok, String msg){
		String pos = (tok != null) ? "[Linha " + tok.getLine() + ", Coluna " + tok.getPos() + "] " : "";
		throw new RuntimeException("Erro Semantico: " + pos + msg);
	}

	private Tipo converterTipo(PDefTipo node){
		return (node instanceof ATipoNumeroDefTipo) ? Tipo.NUMERO : Tipo.BOOLEANO;
	}

	private TipoFuncao extrairAssinatura(AAssinatura ass){
		List<Tipo> params = new ArrayList<>();
		for(Object obj : ass.getParametros()){
			PParametroAssinatura pa = (PParametroAssinatura) obj;
			if(pa instanceof ATipoParametroAssinatura){
				params.add(converterTipo(((ATipoParametroAssinatura) pa).getDefTipo()));
			}else{
				AAssinatura sub = (AAssinatura) ((AAssinaturaParametroAssinatura) pa).getAssinatura();
				params.add(extrairAssinatura(sub));
			}
		}
		return new TipoFuncao(converterTipo(ass.getDefTipo()), params);
	}

	private TipoFuncao extrairTipoFuncao(ADecFuncao dec){
		List<Tipo> params = new ArrayList<>();
		for(Object obj : dec.getParametros()){
			PParametro p = (PParametro) obj;
			if (p instanceof ADefParamIdParametro) {
				params.add(converterTipo(((ADefParamIdParametro) p).getDefTipo()));
			} else {
				AAssinatura ass = (AAssinatura) ((ADefParamFuncaoParametro) p).getAssinatura();
				params.add(extrairAssinatura(ass));
			}
		}
		return new TipoFuncao(converterTipo(dec.getDefTipo()), params);
	}

	@Override
	public void caseAPrograma(APrograma node){
		int pontosEntrada = 0;

		// Primeira passada, registra funcoes globais e valida ponto de entrada (++)
		for (Object obj : node.getDecFuncao()) {
			ADecFuncao dec = (ADecFuncao) obj;
			TIdfuncao tok = dec.getIdfuncao();
			String nome = tok.getText().trim();

			if(dec.getInicio() != null && ++pontosEntrada > 1){
				erro(dec.getInicio(), "Mais de uma funcao marcada com '++' ('" + nome + "').");
			}

			Simbolo sim = new Simbolo(nome, Simbolo.Categoria.FUNCAO,
					extrairTipoFuncao(dec), true, false, tok.getLine(), tok.getPos());
			if(!pilhaEscopos.peek().inserir(sim)){
				erro(tok, "Funcao '" + nome + "' redeclarada ou em conflito com funcao predefinida.");
			}
		}

		if(pontosEntrada == 0){
			erro(null, "Programa nao possui funcao marcada como ponto de entrada '++'.");
		}

		// Segunda passada, valida o corpo de cada funcao
		for(Object obj : node.getDecFuncao()){
			((PDecFuncao) obj).apply(this);
		}
		
		pilhaEscopos.peek().imprimir(new java.io.PrintWriter(System.out, true));
	}

	@Override
	public void caseADecFuncao(ADecFuncao node){
		String nomeFunc = node.getIdfuncao().getText().trim();
		Tipo retornoEsperado = converterTipo(node.getDefTipo());
		abrirEscopo("FUNCAO " + nomeFunc);

		for(Object obj : node.getParametros()){
			PParametro p = (PParametro) obj;
			if(p instanceof ADefParamIdParametro){
				ADefParamIdParametro pid = (ADefParamIdParametro) p;
				TId tok = pid.getId();
				Simbolo sim = new Simbolo(tok.getText().trim(), Simbolo.Categoria.PARAMETRO,
						converterTipo(pid.getDefTipo()), true, false, tok.getLine(), tok.getPos());
				if(!pilhaEscopos.peek().inserir(sim)){
					erro(tok, "Parametro '" + sim.getNome() + "' redeclarado em '" + nomeFunc + "'.");
				}
			}else{
				AAssinatura ass = (AAssinatura) ((ADefParamFuncaoParametro) p).getAssinatura();
				TIdfuncao tok = ass.getIdfuncao();
				Simbolo sim = new Simbolo(tok.getText().trim(), Simbolo.Categoria.PARAMETRO,
						extrairAssinatura(ass), true, false, tok.getLine(), tok.getPos());
				if(!pilhaEscopos.peek().inserir(sim)){
					erro(tok, "Parametro de funcao '" + sim.getNome() + "' redeclarado em '" + nomeFunc + "'.");
				}
			}
		}

		node.getCorpo().apply(this);
		Tipo tipoCorpo = tipos.get(node.getCorpo());
		if(!retornoEsperado.compativelCom(tipoCorpo)){
			erro(node.getIdfuncao(), "Retorno incompativel em '" + nomeFunc
					+ "': esperado '" + retornoEsperado + "', encontrado '" + tipoCorpo + "'.");
		}
		fecharEscopo();
	}

	@Override
	public void caseABlocoExp(ABlocoExp node){
		abrirEscopo("BLOCO");

		for(Object obj : node.getConstantes()){
			ADefConst def = (ADefConst) obj;
			TIdconst tok = def.getIdconst();
			Tipo tipoDecl = converterTipo(def.getDefTipo());

			def.getValor().apply(this);
			Tipo tipoVal = tipos.get(def.getValor());
			if(!tipoDecl.compativelCom(tipoVal)){
				erro(tok, "Tipo incompativel na constante '" + tok.getText().trim()
						+ "': esperado '" + tipoDecl + "', encontrado '" + tipoVal + "'.");
			}

			Simbolo sim = new Simbolo(tok.getText().trim(), Simbolo.Categoria.CONSTANTE,
					tipoDecl, true, false, tok.getLine(), tok.getPos());
			if(!pilhaEscopos.peek().inserir(sim)){
				erro(tok, "Constante '" + sim.getNome() + "' redeclarada no mesmo bloco.");
			}
		}

		node.getCorpo().apply(this);
		tipos.put(node, tipos.get(node.getCorpo()));
		fecharEscopo();
	}

	@Override
	public void caseAGuardaExp(AGuardaExp node){
		Tipo tipoFinal = null;

		for(Object obj : node.getCasos()){
			AExpGuarda caso = (AExpGuarda) obj;
			caso.getCondicao().apply(this);
			if(tipos.get(caso.getCondicao()) != Tipo.BOOLEANO) {
				erro(null, "Condicao da guarda deve ser do tipo 'booleano'.");
			}

			caso.getResultado().apply(this);
			tipoFinal = unificarRamo(tipoFinal, tipos.get(caso.getResultado()));
		}

		node.getPadrao().apply(this);
		tipos.put(node, unificarRamo(tipoFinal, tipos.get(node.getPadrao())));
	}

	private Tipo unificarRamo(Tipo acumulado, Tipo atual){
		if(acumulado == null) return atual;
		if(acumulado.ehNumerico() && atual.ehNumerico()) return Tipo.promoverNumerico(acumulado, atual);
		if(acumulado.compativelCom(atual)) return acumulado;
		erro(null, "Ramos da guarda com tipos incompativeis: '" + acumulado + "' e '" + atual + "'.");
		return null;
	}

	@Override
	public void caseAChamadaExp(AChamadaExp node){
		TIdfuncao tok = node.getIdfuncao();
		Simbolo sim = pilhaEscopos.peek().buscar(tok.getText().trim());
		if(sim == null || !(sim.getTipo() instanceof TipoFuncao)){
			erro(tok, "Funcao '" + tok.getText().trim() + "' nao declarada.");
		}

		TipoFuncao tf = (TipoFuncao) sim.getTipo();
		List<?> args = node.getArgs();
		if(args.size() != tf.getTiposParametros().size()){
			erro(tok, "Numero incorreto de argumentos para '" + sim.getNome() + "'.");
		}

		for(int i = 0; i < args.size(); i++){
			PArg arg = (PArg) args.get(i);
			Tipo esperado = tf.getTiposParametros().get(i);
			Tipo fornecido;

			if(arg instanceof AExpArg){
				PExp exp = ((AExpArg) arg).getExp();
				exp.apply(this);
				fornecido = tipos.get(exp);
			}else{
				TIdfuncao fTok = ((AIdfuncaoArg) arg).getIdfuncao();
				Simbolo fSim = pilhaEscopos.peek().buscar(fTok.getText().trim());
				if(fSim == null) erro(fTok, "Funcao '" + fTok.getText().trim() + "' nao declarada.");
				fornecido = fSim.getTipo();
			}

			if(!esperado.compativelCom(fornecido)){
				erro(tok, "Argumento " + (i + 1) + " incompativel em '" + sim.getNome()
						+ "': esperado '" + esperado + "', encontrado '" + fornecido + "'.");
			}
		}

		tipos.put(node, tf.getTipoRetorno());
	}

	@Override public void outANumeroExp(ANumeroExp n){
		tipos.put(n, (n.getNumero() instanceof ANumeroRealNumero) ? Tipo.REAL : Tipo.INTEIRO);
	}

	@Override public void outABooleanoExp(ABooleanoExp n) { tipos.put(n, Tipo.BOOLEANO);}

	@Override public void outAIdExp(AIdExp n){
		Simbolo s = pilhaEscopos.peek().buscar(n.getId().getText().trim());
		if(s == null) erro(n.getId(), "Identificador '" + n.getId().getText().trim() + "' nao declarado.");
		tipos.put(n, s.getTipo());
	}

	@Override public void outAIdconstExp(AIdconstExp n){
		Simbolo s = pilhaEscopos.peek().buscar(n.getIdconst().getText().trim());
		if(s == null) erro(n.getIdconst(), "Constante '" + n.getIdconst().getText().trim() + "' nao declarada.");
		tipos.put(n, s.getTipo());
	}

	private void checarArit(Node n, PExp esq, PExp dir, String op, Tipo fixo){
		Tipo t1 = tipos.get(esq), t2 = tipos.get(dir);
		if(!t1.ehNumerico() || !t2.ehNumerico()) erro(null, "Operador '" + op + "' exige operandos numericos.");
		tipos.put(n, fixo != null ? fixo : Tipo.promoverNumerico(t1, t2));
	}

	private void checarBool(Node n, PExp esq, PExp dir, String op){
		if(tipos.get(esq) != Tipo.BOOLEANO || tipos.get(dir) != Tipo.BOOLEANO)
			erro(null, "Operador '" + op + "' exige operandos booleanos.");
		tipos.put(n, Tipo.BOOLEANO);
	}

	private void checarRel(Node n, PExp esq, PExp dir, String op){
		if(!tipos.get(esq).ehNumerico() || !tipos.get(dir).ehNumerico())
			erro(null, "Operador '" + op + "' exige operandos numericos.");
		tipos.put(n, Tipo.BOOLEANO);
	}

	@Override public void outASomaExp(ASomaExp n){checarArit(n, n.getEsq(), n.getDir(), "+", null);}
	@Override public void outASubtracaoExp(ASubtracaoExp n){checarArit(n, n.getEsq(), n.getDir(), "-", null);}
	@Override public void outAMultiplicacaoExp(AMultiplicacaoExp n){checarArit(n, n.getEsq(), n.getDir(), ".", null);}
	@Override public void outAPotenciaExp(APotenciaExp n){checarArit(n, n.getEsq(), n.getDir(), "�", null);}
	@Override public void outADivisaoRealExp(ADivisaoRealExp n){checarArit(n, n.getEsq(), n.getDir(), "/", Tipo.REAL);}
	@Override public void outADivisaoInteiraExp(ADivisaoInteiraExp n){checarArit(n, n.getEsq(), n.getDir(), "//", Tipo.INTEIRO);}
	@Override public void outARestoExp(ARestoExp n){checarArit(n, n.getEsq(), n.getDir(), "\\", Tipo.INTEIRO);}
	@Override public void outAOuExp(AOuExp n){checarBool(n, n.getEsq(), n.getDir(), "v");}
	@Override public void outAEExp(AEExp n){checarBool(n, n.getEsq(), n.getDir(), "^");}
	@Override public void outAMaiorQueExp(AMaiorQueExp n){checarRel(n, n.getEsq(), n.getDir(), ">>");}
	@Override public void outAMenorQueExp(AMenorQueExp n){checarRel(n, n.getEsq(), n.getDir(), "<<");}

	@Override public void outAIgualExp(AIgualExp n){
		if(!tipos.get(n.getEsq()).compativelCom(tipos.get(n.getDir())))
			erro(null, "Operador '==' exige operandos compativeis.");
		tipos.put(n, Tipo.BOOLEANO);
	}

	@Override public void outANegativoExp(ANegativoExp n){
		Tipo t = tipos.get(n.getExp());
		if(!t.ehNumerico()) erro(null, "Operador unario '-' exige operando numerico.");
		tipos.put(n, t);
	}

	@Override public void outANegacaoExp(ANegacaoExp n){
		if(tipos.get(n.getExp()) != Tipo.BOOLEANO) erro(null, "Operador exige operando booleano.");
		tipos.put(n, Tipo.BOOLEANO);
	}
}