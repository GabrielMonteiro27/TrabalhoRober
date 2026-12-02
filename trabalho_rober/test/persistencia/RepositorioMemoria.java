package persistencia;

/**
 * Repositório usado só nos testes: guarda a base na memória, sem gravar arquivo.
 * <p>
 * Como o {@code GerenciadorEventos} depende da interface {@link Repositorio},
 * e não de {@link RepositorioArquivo}, os testes podem trocar o arquivo por
 * esta classe. Isso deixa os testes rápidos e sem arquivos sobrando no disco.
 */
public class RepositorioMemoria implements Repositorio {

    private BaseDeDados salva = new BaseDeDados();
    private int vezesSalvo = 0;

    /**
     * Guarda a base na memória.
     *
     * @param dados base a guardar
     */
    @Override
    public void salvar(BaseDeDados dados) {
        salva = dados;
        vezesSalvo++;
    }

    /** @return a última base guardada, ou uma base vazia */
    @Override
    public BaseDeDados carregar() {
        return salva;
    }

    /** @return quantas vezes {@link #salvar(BaseDeDados)} foi chamado */
    public int getVezesSalvo() {
        return vezesSalvo;
    }

    /** @return o nome da classe e quantas vezes salvou */
    @Override
    public String toString() {
        return "RepositorioMemoria[salvo " + vezesSalvo + " vezes]";
    }

    /**
     * Dois repositórios em memória são iguais quando guardam a mesma base.
     *
     * @param obj objeto a comparar
     * @return {@code true} se guardar a mesma base
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        return salva.equals(((RepositorioMemoria) obj).salva);
    }

    /** @return código hash da base guardada */
    @Override
    public int hashCode() {
        return salva.hashCode();
    }
}
