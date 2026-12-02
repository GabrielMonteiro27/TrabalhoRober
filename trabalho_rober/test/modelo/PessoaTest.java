package modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Testes de {@link Pessoa}, {@link Participante} e {@link Organizador}:
 * validações, polimorfismo e equals/hashCode pelo CPF.
 */
class PessoaTest {

    @Test
    @DisplayName("CPF com pontos e traço é guardado só com os dígitos")
    void cpfFormatadoEhNormalizado() {
        Participante ana = new Participante("Ana Souza", "987.654.321-00", "ana@email.com", "IFES");
        assertEquals("98765432100", ana.getCpf());
        assertEquals("987.654.321-00", ana.getCpfFormatado());
    }

    @Test
    @DisplayName("CPF sem 11 dígitos é recusado (RN08)")
    void cpfInvalidoEhRecusado() {
        assertThrows(IllegalArgumentException.class,
                () -> new Participante("Ana Souza", "123", "ana@email.com", "IFES"));
        assertThrows(IllegalArgumentException.class,
                () -> new Participante("Ana Souza", "9876543210a", "ana@email.com", "IFES"));
    }

    @Test
    @DisplayName("E-mail fora do formato nome@dominio.com é recusado (RN08)")
    void emailInvalidoEhRecusado() {
        assertThrows(IllegalArgumentException.class,
                () -> new Participante("Ana Souza", "98765432100", "ana@email", "IFES"));
        assertThrows(IllegalArgumentException.class,
                () -> new Organizador("Carlos Lima", "12345678900", "carlos.email.com", "Coordenador"));
    }

    @Test
    @DisplayName("Nome, instituição e cargo vazios são recusados")
    void camposVaziosSaoRecusados() {
        assertThrows(IllegalArgumentException.class,
                () -> new Participante("   ", "98765432100", "ana@email.com", "IFES"));
        assertThrows(IllegalArgumentException.class,
                () -> new Participante("Ana Souza", "98765432100", "ana@email.com", ""));
        assertThrows(IllegalArgumentException.class,
                () -> new Organizador("Carlos Lima", "12345678900", "carlos@ifes.edu.br", null));
    }

    @Test
    @DisplayName("getTipo e getDetalhe respondem de acordo com a subclasse (polimorfismo)")
    void polimorfismo() {
        Pessoa participante = new Participante("Ana Souza", "98765432100", "ana@email.com", "IFES");
        Pessoa organizador = new Organizador("Carlos Lima", "12345678900", "carlos@ifes.edu.br", "Coordenador");
        assertEquals("Participante", participante.getTipo());
        assertEquals("IFES", participante.getDetalhe());
        assertEquals("Organizador", organizador.getTipo());
        assertEquals("Coordenador", organizador.getDetalhe());
    }

    @Test
    @DisplayName("Pessoas com o mesmo CPF são iguais, mesmo de tipos diferentes")
    void equalsEHashCodePeloCpf() {
        Pessoa ana = new Participante("Ana Souza", "98765432100", "ana@email.com", "IFES");
        Pessoa mesmoCpf = new Organizador("Outro Nome", "987.654.321-00", "outro@email.com", "Cargo");
        Pessoa outroCpf = new Participante("Ana Souza", "11122233344", "ana@email.com", "IFES");
        assertEquals(ana, mesmoCpf);
        assertEquals(ana.hashCode(), mesmoCpf.hashCode());
        assertNotEquals(ana, outroCpf);
    }

    @Test
    @DisplayName("toString mostra tipo, nome e CPF formatado")
    void toStringMostraOsDados() {
        Pessoa ana = new Participante("Ana Souza", "98765432100", "ana@email.com", "IFES");
        String texto = ana.toString();
        assertTrue(texto.contains("Participante"));
        assertTrue(texto.contains("Ana Souza"));
        assertTrue(texto.contains("987.654.321-00"));
        assertFalse(texto.contains("98765432100"));
    }
}
