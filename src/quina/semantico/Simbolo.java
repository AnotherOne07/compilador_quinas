package quina.semantico;

public class Simbolo {

	public enum Categoria {
		FUNCAO, PARAMETRO, CONSTANTE
	}

	private final String nome;
	private final Categoria categoria;
	private final Tipo tipo;
	private boolean inicializado;
	private final boolean predefinida;
	private final int linha;
	private final int coluna;

	public Simbolo(String nome, Categoria categoria, Tipo tipo, boolean inicializado,
			boolean predefinida, int linha, int coluna) {
		this.nome = nome;
		this.categoria = categoria;
		this.tipo = tipo;
		this.inicializado = inicializado;
		this.predefinida = predefinida;
		this.linha = linha;
		this.coluna = coluna;
	}

	public String getNome()         { return nome; }
	public Categoria getCategoria() { return categoria; }
	public Tipo getTipo()           { return tipo; }
	public boolean isInicializado() { return inicializado; }
	public void setInicializado(boolean inicializado) { this.inicializado = inicializado; }
	public boolean isPredefinida()  { return predefinida; }
	public int getLinha()           { return linha; }
	public int getColuna()          { return coluna; }

	@Override
	public String toString() {
		String origem = predefinida ? "predefinida" : ("linha " + linha + ", col " + coluna);
		return String.format("%-20s | %-10s | %-30s | def=%-5s | %s",
				nome, categoria, tipo, inicializado, origem);
	}
}