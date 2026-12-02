package modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Testes de {@link Evento}, {@link EventoPresencial} e {@link EventoOnline}:
 * vagas, prazo, status, ordenação e polimorfismo.
 * <p>
 * As datas são calculadas a partir de hoje, para os testes continuarem
 * passando em qualquer dia em que forem executados.
 */
class EventoTest {

    private Organizador organizador;
    private Participante ana;
    private Participante bruno;
    private LocalDateTime daquiDezDias;

    @BeforeEach
    void preparar() {
        organizador = new Organizador("Carlos Lima", "12345678900", "carlos@ifes.edu.br", "Coordenador");
        ana = new Participante("Ana Souza", "98765432100", "ana@email.com", "IFES");
        bruno = new Participante("Bruno Costa", "11122233344", "bruno@email.com", "UFES");
        daquiDezDias = LocalDateTime.now().plusDays(10).withSecond(0).withNano(0);
    }

    private EventoPresencial novoEvento(String codigo, int vagas) {
        return new EventoPresencial(codigo, "Semana de Tecnologia", "Palestras", daquiDezDias,
                daquiDezDias.toLocalDate().minusDays(1), vagas, organizador, "Av. Principal, 1000", "Auditório B");
    }

    private Inscricao inscrever(Participante participante, Evento evento) {
        Inscricao inscricao = new Inscricao(participante, evento, LocalDateTime.now());
        evento.adicionarInscricao(inscricao);
        return inscricao;
    }

    @Test
    @DisplayName("Vagas disponíveis contam só as inscrições confirmadas")
    void vagasContamSoConfirmadas() {
        Evento evento = novoEvento("EV001", 3);
        inscrever(ana, evento);
        Inscricao doBruno = inscrever(bruno, evento);
        assertEquals(1, evento.getVagasDisponiveis());
        doBruno.cancelar();
        assertEquals(2, evento.getVagasDisponiveis());
    }

    @Test
    @DisplayName("Data-limite depois da data do evento é recusada (RN08)")
    void dataLimiteDepoisDoEventoEhRecusada() {
        LocalDate diaSeguinte = daquiDezDias.toLocalDate().plusDays(1);
        assertThrows(IllegalArgumentException.class, () -> new EventoPresencial("EV001", "Título", "Descrição",
                daquiDezDias, diaSeguinte, 10, organizador, "Endereço", "Sala"));
    }

    @Test
    @DisplayName("Vagas devem ser maiores que zero e não menores que os inscritos")
    void capacidadeInvalidaEhRecusada() {
        Evento evento = novoEvento("EV001", 5);
        assertThrows(IllegalArgumentException.class, () -> evento.setCapacidade(0));
        inscrever(ana, evento);
        inscrever(bruno, evento);
        assertThrows(IllegalArgumentException.class, () -> evento.setCapacidade(1));
        evento.setCapacidade(2);
        assertEquals(0, evento.getVagasDisponiveis());
    }

    @Test
    @DisplayName("Aceita inscrição até a data-limite, inclusive, e não depois (RN04)")
    void aceitaInscricaoAteADataLimite() {
        Evento evento = novoEvento("EV001", 10);
        LocalDate limite = evento.getDataLimiteInscricao();
        assertTrue(evento.aceitaInscricao(limite.minusDays(1)));
        assertTrue(evento.aceitaInscricao(limite));
        assertFalse(evento.aceitaInscricao(limite.plusDays(1)));
    }

    @Test
    @DisplayName("Cancelar o evento cancela todas as inscrições (RN07)")
    void cancelarEventoCancelaInscricoes() {
        Evento evento = novoEvento("EV001", 10);
        Inscricao daAna = inscrever(ana, evento);
        Inscricao doBruno = inscrever(bruno, evento);
        evento.cancelar();
        assertEquals(StatusEvento.CANCELADO, evento.getStatus());
        assertFalse(daAna.estaConfirmada());
        assertFalse(doBruno.estaConfirmada());
        assertFalse(evento.aceitaInscricao(LocalDate.now()));
    }

    @Test
    @DisplayName("Evento cuja data já passou vira REALIZADO")
    void eventoNoPassadoViraRealizado() {
        Evento evento = novoEvento("EV001", 10);
        evento.atualizarStatus(LocalDateTime.now());
        assertEquals(StatusEvento.ABERTO, evento.getStatus());
        evento.atualizarStatus(daquiDezDias.plusHours(1));
        assertEquals(StatusEvento.REALIZADO, evento.getStatus());
    }

    @Test
    @DisplayName("compareTo ordena os eventos pela data")
    void compareToOrdenaPorData() {
        Evento antes = novoEvento("EV002", 10);
        Evento depois = new EventoOnline("EV001", "Live", "Bate-papo", daquiDezDias.plusDays(5),
                daquiDezDias.toLocalDate(), 100, organizador, "https://meet.exemplo.com/live", "Google Meet");
        assertTrue(antes.compareTo(depois) < 0);
        assertTrue(depois.compareTo(antes) > 0);
    }

    @Test
    @DisplayName("getInformacoesAcesso responde de acordo com o tipo (polimorfismo)")
    void informacoesDeAcessoPolimorficas() {
        Evento presencial = novoEvento("EV001", 10);
        Evento online = new EventoOnline("EV002", "Live", "Bate-papo", daquiDezDias, daquiDezDias.toLocalDate(),
                100, organizador, "https://meet.exemplo.com/live", "Google Meet");
        assertEquals("Av. Principal, 1000 — Auditório B", presencial.getInformacoesAcesso());
        assertEquals("https://meet.exemplo.com/live (Google Meet)", online.getInformacoesAcesso());
        assertEquals("Presencial", presencial.getTipo());
        assertEquals("Online", online.getTipo());
    }

    @Test
    @DisplayName("Link sem http:// ou https:// é recusado")
    void linkInvalidoEhRecusado() {
        assertThrows(IllegalArgumentException.class, () -> new EventoOnline("EV001", "Live", "Bate-papo",
                daquiDezDias, daquiDezDias.toLocalDate(), 100, organizador, "meet.exemplo.com", "Google Meet"));
    }

    @Test
    @DisplayName("Taxa de presença é presentes ÷ confirmados, e zero sem inscritos")
    void taxaDePresenca() {
        Evento evento = novoEvento("EV001", 10);
        assertEquals(0.0, evento.getTaxaPresenca(), 0.0001);
        inscrever(ana, evento).registrarPresenca();
        inscrever(bruno, evento);
        assertEquals(0.5, evento.getTaxaPresenca(), 0.0001);
        assertEquals(1, evento.getQuantidadePresentes());
    }

    @Test
    @DisplayName("Eventos com o mesmo código são iguais")
    void equalsPeloCodigo() {
        Evento evento = novoEvento("EV001", 10);
        Evento mesmoCodigo = novoEvento("ev001", 50);
        assertEquals(evento, mesmoCodigo);
        assertEquals(evento.hashCode(), mesmoCodigo.hashCode());
    }
}
