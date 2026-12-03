package quina.semantico;

import java.util.List;
import java.util.stream.Collectors;

public class TipoFuncao extends Tipo {

	private final Tipo tipoRetorno;
	private final List<Tipo> tiposParametros;

	public TipoFuncao(Tipo tipoRetorno, List<Tipo> tiposParametros) {
		super("funcao");
		this.tipoRetorno = tipoRetorno;
		this.tiposParametros = tiposParametros;
	}

	public Tipo getTipoRetorno() {
		return tipoRetorno;
	}

	public List<Tipo> getTiposParametros() {
		return tiposParametros;
	}

	/**
	 * Equivalencia estrutural para validacao de funcoes de alta ordem.
	 */
	@Override
	public boolean compativelCom(Tipo outro) {
		if (outro == null) {
			return false;
		}
		if (outro == ERRO) {
			return true;
		}
		if (!(outro instanceof TipoFuncao)) {
			return false;
		}

		TipoFuncao outra = (TipoFuncao) outro;
		if (!this.tipoRetorno.compativelCom(outra.tipoRetorno)) {
			return false;
		}
		if (this.tiposParametros.size() != outra.tiposParametros.size()) {
			return false;
		}

		for (int i = 0; i < this.tiposParametros.size(); i++) {
			if (!this.tiposParametros.get(i).compativelCom(outra.tiposParametros.get(i))) {
				return false;
			}
		}
		return true;
	}

	@Override
	public String toString() {
		String params = tiposParametros.stream()
				.map(Tipo::toString)
				.collect(Collectors.joining(" | "));
		return tipoRetorno + "[" + params + "]";
	}
}