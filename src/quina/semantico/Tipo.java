package quina.semantico;

public class Tipo {

	public static final Tipo INTEIRO  = new Tipo("inteiro");
	public static final Tipo REAL     = new Tipo("real");
	public static final Tipo NUMERO   = new Tipo("numero");
	public static final Tipo BOOLEANO = new Tipo("booleano");
	public static final Tipo ERRO     = new Tipo("erro");

	private final String nome;

	protected Tipo(String nome) {
		this.nome = nome;
	}

	public String getNome() {
		return nome;
	}

	public boolean ehNumerico() {
		return this == INTEIRO || this == REAL || this == NUMERO;
	}

	/**
	 * Verifica se o tipo esperado (this) aceita o tipo fornecido (outro).
	 * Modela a compatibilidade dentro da hierarquia numerica (inteiro/real -> numero).
	 */
	public boolean compativelCom(Tipo outro) {
		if (outro == null) {
			return false;
		}
		if (this == ERRO || outro == ERRO) {
			return true;
		}
		if (this == outro) {
			return true;
		}
		return this.ehNumerico() && outro.ehNumerico();
	}

	/**
	 * Promocao numerica da especificacao: inteiro combinado com real vira real.
	 */
	public static Tipo promoverNumerico(Tipo t1, Tipo t2) {
		if (t1 == null || t2 == null || t1 == ERRO || t2 == ERRO) {
			return ERRO;
		}
		if (!t1.ehNumerico() || !t2.ehNumerico()) {
			return ERRO;
		}
		if (t1 == REAL || t2 == REAL) {
			return REAL;
		}
		if (t1 == NUMERO || t2 == NUMERO) {
			return NUMERO;
		}
		return INTEIRO;
	}

	@Override
	public String toString() {
		return nome;
	}
}