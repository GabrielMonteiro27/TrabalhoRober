package modelo;

/**
 * Situação de um evento.
 * <ul>
 *   <li>{@link #ABERTO}: aceita inscrições até a data-limite;</li>
 *   <li>{@link #CANCELADO}: cancelado pela organização (RN07);</li>
 *   <li>{@link #REALIZADO}: a data e a hora do evento já passaram.</li>
 * </ul>
 * Observação: em um {@code enum} o método {@code equals} é {@code final} na
 * classe {@link Enum} e não pode ser sobrescrito. Constantes de enum são
 * comparadas com {@code ==}.
 */
public enum StatusEvento {

    /** Aceita inscrições até a data-limite. */
    ABERTO("Aberto"),
    /** Cancelado pela organização. */
    CANCELADO("Cancelado"),
    /** A data do evento já passou. */
    REALIZADO("Realizado");

    private final String descricao;

    StatusEvento(String descricao) {
        this.descricao = descricao;
    }

    /**
     * @return nome do status para mostrar ao usuário, por exemplo "Aberto"
     */
    public String getDescricao() {
        return descricao;
    }

    /**
     * @return a descrição do status, por exemplo "Aberto"
     */
    @Override
    public String toString() {
        return descricao;
    }
}
