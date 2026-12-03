package quina.semantico;

import java.io.PrintWriter;
import java.util.LinkedHashMap;
import java.util.Map;

public class TabelaSimbolos {

	private final String nomeEscopo;
	private final TabelaSimbolos pai;
	private final Map<String, Simbolo> simbolos = new LinkedHashMap<>();

	public TabelaSimbolos(String nomeEscopo, TabelaSimbolos pai) {
		this.nomeEscopo = nomeEscopo;
		this.pai = pai;
	}

	/**
	 * Insere o simbolo apenas se ainda nao existir no escopo corrente.
	 */
	public boolean inserir(Simbolo simbolo) {
		if (simbolos.containsKey(simbolo.getNome())) {
			return false;
		}
		simbolos.put(simbolo.getNome(), simbolo);
		return true;
	}

	public Simbolo buscarLocal(String nome) {
		return simbolos.get(nome);
	}

	/**
	 * Regra do aninhamento mais proximo: procura do escopo atual ate o global.
	 */
	public Simbolo buscar(String nome) {
		for (TabelaSimbolos atual = this; atual != null; atual = atual.pai) {
			Simbolo encontrado = atual.simbolos.get(nome);
			if (encontrado != null) {
				return encontrado;
			}
		}
		return null;
	}

	public TabelaSimbolos getPai() {
		return pai;
	}

	public String getNomeEscopo() {
		return nomeEscopo;
	}

	public void imprimir(PrintWriter pw) {
		String paiInfo = (pai == null) ? "nenhum" : pai.getNomeEscopo();
		pw.println("--- Escopo: " + nomeEscopo + " (pai: " + paiInfo + ") ---");
		if (simbolos.isEmpty()) {
			pw.println("  (vazio)");
		} else {
			for (Simbolo s : simbolos.values()) {
				pw.println("  " + s);
			}
		}
	}
}