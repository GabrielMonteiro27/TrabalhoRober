package modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Testes de {@link Inscricao}: status, presença, reativação e equals.
 */
class InscricaoTest {

    private Participante ana;
    private Evento evento;

    @BeforeEach
    void preparar() {
        Organizador organizador = new Organizador("Carlos Lima", "12345678900", "carlos@ifes.edu.br", "Coordenador");
        ana = new Participante("Ana Souza", "98765432100", "ana@email.com", "IFES");
        LocalDateTime data = LocalDateTime.now().plusDays(10);
        evento = new EventoPresencial("EV001", "Semana de Tecnologia", "Palestras", data, data.toLocalDate(),
                10, organizador, "Av. Principal, 1000", "Auditório B");
    }

    @Test
    @DisplayName("Nova inscrição começa confirmada e sem presença")
    void novaInscricaoEhConfirmada() {
        Inscricao inscricao = new Inscricao(ana, evento, LocalDateTime.now());
        assertTrue(inscricao.estaConfirmada());
        assertEquals(StatusInscricao.CONFIRMADA, inscricao.getStatus());
        assertFalse(inscricao.isPresente());
    }

    @Test
    @DisplayName("Só é possível registrar presença em inscrição confirmada")
    void presencaSoEmInscricaoConfirmada() {
        Inscricao inscricao = new Inscricao(ana, evento, LocalDateTime.now());
        inscricao.registrarPresenca();
        assertTrue(inscricao.isPresente());
        inscricao.cancelar();
        assertFalse(inscricao.isPresente());
        assertThrows(IllegalStateException.class, inscricao::registrarPresenca);
    }

    @Test
    @DisplayName("Reativar uma inscrição cancelada a confirma de novo")
    void reativarConfirmaDeNovo() {
        Inscricao inscricao = new Inscricao(ana, evento, LocalDateTime.now().minusDays(1));
        inscricao.cancelar();
        LocalDateTime agora = LocalDateTime.now();
        inscricao.reativar(agora);
        assertTrue(inscricao.estaConfirmada());
        assertEquals(agora, inscricao.getDataInscricao());
    }

    @Test
    @DisplayName("Inscrições do mesmo participante no mesmo evento são iguais")
    void equalsPorParticipanteEEvento() {
        Inscricao primeira = new Inscricao(ana, evento, LocalDateTime.now());
        Inscricao segunda = new Inscricao(ana, evento, LocalDateTime.now().plusHours(2));
        Participante bruno = new Participante("Bruno Costa", "11122233344", "bruno@email.com", "UFES");
        Inscricao doBruno = new Inscricao(bruno, evento, LocalDateTime.now());
        assertEquals(primeira, segunda);
        assertEquals(primeira.hashCode(), segunda.hashCode());
        assertNotEquals(primeira, doBruno);
    }

    @Test
    @DisplayName("Participante, evento e data são obrigatórios")
    void dadosObrigatorios() {
        assertThrows(IllegalArgumentException.class, () -> new Inscricao(null, evento, LocalDateTime.now()));
        assertThrows(IllegalArgumentException.class, () -> new Inscricao(ana, null, LocalDateTime.now()));
    }
}
