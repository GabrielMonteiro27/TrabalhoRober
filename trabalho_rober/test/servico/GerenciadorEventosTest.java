package servico;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import excecao.CadastroDuplicadoException;
import excecao.EntidadeNaoEncontradaException;
import excecao.InscricaoDuplicadaException;
import excecao.InscricoesEncerradasException;
import excecao.SistemaEventosException;
import excecao.VagasEsgotadasException;
import modelo.Evento;
import modelo.EventoPresencial;
import modelo.Inscricao;
import modelo.Organizador;
import modelo.Participante;
import modelo.StatusEvento;
import persistencia.RepositorioMemoria;

/**
 * Testes das regras de negócio (RN01 a RN09) no {@link GerenciadorEventos}.
 * <p>
 * Usa o {@link RepositorioMemoria} no lugar do arquivo: como o gerenciador
 * depende da interface {@code Repositorio}, ele funciona igual com qualquer
 * implementação.
 */
class GerenciadorEventosTest {

    private static final String CPF_CARLOS = "12345678900";
    private static final String CPF_ANA = "98765432100";
    private static final String CPF_BRUNO = "11122233344";

    private RepositorioMemoria repositorio;
    private GerenciadorEventos gerenciador;
    private Organizador carlos;
    private Evento semana;

    @BeforeEach
    void preparar() throws Exception {
        repositorio = new RepositorioMemoria();
        gerenciador = new GerenciadorEventos(repositorio);
        carlos = new Organizador("Carlos Lima", CPF_CARLOS, "carlos@ifes.edu.br", "Coordenador de Extensão");
        gerenciador.cadastrarPessoa(carlos);
        gerenciador.cadastrarPessoa(new Participante("Ana Souza", CPF_ANA, "ana@email.com", "IFES"));
        gerenciador.cadastrarPessoa(new Participante("Bruno Costa", CPF_BRUNO, "bruno@email.com", "UFES"));
        semana = cadastrarEvento(10, LocalDateTime.now().plusDays(10), LocalDate.now().plusDays(8));
    }

    /** Cadastra um evento presencial com o próximo código disponível. */
    private Evento cadastrarEvento(int vagas, LocalDateTime data, LocalDate limite) throws Exception {
        Evento evento = new EventoPresencial(gerenciador.gerarCodigoEvento(), "Evento de teste", "Descrição",
                data, limite, vagas, carlos, "Av. Principal, 1000", "Auditório B");
        gerenciador.cadastrarEvento(evento);
        return evento;
    }

    // ------------------------------------------------------------------
    // Pessoas
    // ------------------------------------------------------------------

    @Test
    @DisplayName("RN01: não cadastra duas pessoas com o mesmo CPF")
    void cpfRepetidoEhRecusado() {
        Participante repetida = new Participante("Outra Pessoa", "987.654.321-00", "outra@email.com", "IFES");
        assertThrows(CadastroDuplicadoException.class, () -> gerenciador.cadastrarPessoa(repetida));
        assertEquals(3, gerenciador.listarPessoas().size());
    }

    @Test
    @DisplayName("RN05: CPF inexistente lança EntidadeNaoEncontradaException")
    void cpfInexistente() {
        assertThrows(EntidadeNaoEncontradaException.class, () -> gerenciador.buscarPessoa("99999999999"));
    }

    @Test
    @DisplayName("Organizador não é encontrado como participante, e vice-versa")
    void buscaPorTipo() throws EntidadeNaoEncontradaException {
        assertThrows(EntidadeNaoEncontradaException.class, () -> gerenciador.buscarParticipante(CPF_CARLOS));
        assertThrows(EntidadeNaoEncontradaException.class, () -> gerenciador.buscarOrganizador(CPF_ANA));
        assertSame(carlos, gerenciador.buscarOrganizador("123.456.789-00"));
    }

    @Test
    @DisplayName("listarPessoas devolve em ordem alfabética")
    void pessoasEmOrdemAlfabetica() {
        List<modelo.Pessoa> pessoas = gerenciador.listarPessoas();
        assertEquals("Ana Souza", pessoas.get(0).getNome());
        assertEquals("Bruno Costa", pessoas.get(1).getNome());
        assertEquals("Carlos Lima", pessoas.get(2).getNome());
    }

    @Test
    @DisplayName("RN09: não remove quem organiza evento nem quem tem inscrição confirmada")
    void remocaoBloqueada() throws Exception {
        gerenciador.inscrever(CPF_ANA, semana.getCodigo());
        assertThrows(SistemaEventosException.class, () -> gerenciador.removerPessoa(CPF_CARLOS));
        assertThrows(SistemaEventosException.class, () -> gerenciador.removerPessoa(CPF_ANA));
        gerenciador.removerPessoa(CPF_BRUNO);
        assertFalse(gerenciador.existePessoa(CPF_BRUNO));
    }

    // ------------------------------------------------------------------
    // Inscrições
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Inscrição válida ocupa uma vaga")
    void inscricaoValida() throws Exception {
        Inscricao inscricao = gerenciador.inscrever(CPF_ANA, "ev001");
        assertTrue(inscricao.estaConfirmada());
        assertEquals(9, semana.getVagasDisponiveis());
    }

    @Test
    @DisplayName("RN02: não inscreve quando as vagas acabaram")
    void semVagas() throws Exception {
        Evento oficina = cadastrarEvento(1, LocalDateTime.now().plusDays(5), LocalDate.now().plusDays(4));
        gerenciador.inscrever(CPF_ANA, oficina.getCodigo());
        assertThrows(VagasEsgotadasException.class, () -> gerenciador.inscrever(CPF_BRUNO, oficina.getCodigo()));
    }

    @Test
    @DisplayName("RN03: não inscreve a mesma pessoa duas vezes no mesmo evento")
    void inscricaoDuplicada() throws Exception {
        gerenciador.inscrever(CPF_ANA, semana.getCodigo());
        assertThrows(InscricaoDuplicadaException.class, () -> gerenciador.inscrever(CPF_ANA, semana.getCodigo()));
        assertEquals(1, semana.getQuantidadeConfirmadas());
    }

    @Test
    @DisplayName("RN04: não inscreve depois da data-limite")
    void prazoEncerrado() throws Exception {
        Evento encerrado = cadastrarEvento(10, LocalDateTime.now().plusDays(5), LocalDate.now().minusDays(1));
        assertThrows(InscricoesEncerradasException.class,
                () -> gerenciador.inscrever(CPF_ANA, encerrado.getCodigo()));
    }

    @Test
    @DisplayName("RN04: não inscreve em evento cancelado")
    void eventoCancelado() throws Exception {
        gerenciador.cancelarEvento(semana.getCodigo());
        assertThrows(InscricoesEncerradasException.class, () -> gerenciador.inscrever(CPF_ANA, semana.getCodigo()));
    }

    @Test
    @DisplayName("RN05: evento inexistente e organizador como participante são recusados")
    void inscricaoComDadosInexistentes() {
        assertThrows(EntidadeNaoEncontradaException.class, () -> gerenciador.inscrever(CPF_ANA, "EV999"));
        assertThrows(EntidadeNaoEncontradaException.class,
                () -> gerenciador.inscrever(CPF_CARLOS, semana.getCodigo()));
    }

    @Test
    @DisplayName("RN06: cancelar a inscrição libera a vaga")
    void cancelarInscricaoLiberaVaga() throws Exception {
        gerenciador.inscrever(CPF_ANA, semana.getCodigo());
        gerenciador.cancelarInscricao(CPF_ANA, semana.getCodigo());
        assertEquals(10, semana.getVagasDisponiveis());
        assertThrows(EntidadeNaoEncontradaException.class,
                () -> gerenciador.cancelarInscricao(CPF_ANA, semana.getCodigo()));
    }

    @Test
    @DisplayName("Reinscrição depois de cancelar reativa a mesma inscrição")
    void reinscricaoReativa() throws Exception {
        Inscricao primeira = gerenciador.inscrever(CPF_ANA, semana.getCodigo());
        gerenciador.cancelarInscricao(CPF_ANA, semana.getCodigo());
        Inscricao segunda = gerenciador.inscrever(CPF_ANA, semana.getCodigo());
        assertSame(primeira, segunda);
        assertEquals(1, semana.getInscricoes().size());
        assertTrue(segunda.estaConfirmada());
    }

    @Test
    @DisplayName("listarInscricoesDe mostra as inscrições do participante")
    void inscricoesDoParticipante() throws Exception {
        Evento live = cadastrarEvento(50, LocalDateTime.now().plusDays(3), LocalDate.now().plusDays(2));
        gerenciador.inscrever(CPF_ANA, semana.getCodigo());
        gerenciador.inscrever(CPF_ANA, live.getCodigo());
        List<Inscricao> inscricoes = gerenciador.listarInscricoesDe(CPF_ANA);
        assertEquals(2, inscricoes.size());
        assertEquals(live, inscricoes.get(0).getEvento()); // ordem de data: a live acontece antes
    }

    // ------------------------------------------------------------------
    // Eventos e check-in
    // ------------------------------------------------------------------

    @Test
    @DisplayName("RN07: cancelar o evento cancela as inscrições; cancelar de novo é recusado")
    void cancelarEvento() throws Exception {
        gerenciador.inscrever(CPF_ANA, semana.getCodigo());
        gerenciador.inscrever(CPF_BRUNO, semana.getCodigo());
        assertEquals(2, gerenciador.cancelarEvento(semana.getCodigo()));
        assertEquals(StatusEvento.CANCELADO, semana.getStatus());
        assertEquals(0, semana.getQuantidadeConfirmadas());
        assertThrows(SistemaEventosException.class, () -> gerenciador.cancelarEvento(semana.getCodigo()));
    }

    @Test
    @DisplayName("listarEventos ordena por data e marca como REALIZADO o que já passou")
    void listarEventos() throws Exception {
        Evento passado = cadastrarEvento(10, LocalDateTime.now().minusDays(2), LocalDate.now().minusDays(3));
        List<Evento> eventos = gerenciador.listarEventos();
        assertEquals(passado, eventos.get(0));
        assertEquals(StatusEvento.REALIZADO, passado.getStatus());
        assertEquals(StatusEvento.ABERTO, semana.getStatus());
    }

    @Test
    @DisplayName("Check-in: registra presença uma vez e só para inscritos")
    void checkIn() throws Exception {
        gerenciador.inscrever(CPF_ANA, semana.getCodigo());
        Inscricao inscricao = gerenciador.registrarPresenca(CPF_ANA, semana.getCodigo());
        assertTrue(inscricao.isPresente());
        assertThrows(SistemaEventosException.class, () -> gerenciador.registrarPresenca(CPF_ANA, semana.getCodigo()));
        assertThrows(EntidadeNaoEncontradaException.class,
                () -> gerenciador.registrarPresenca(CPF_BRUNO, semana.getCodigo()));
    }

    @Test
    @DisplayName("Códigos de evento são gerados em sequência: EV001, EV002...")
    void codigosEmSequencia() throws Exception {
        assertEquals("EV001", semana.getCodigo());
        Evento proximo = cadastrarEvento(5, LocalDateTime.now().plusDays(1), LocalDate.now());
        assertEquals("EV002", proximo.getCodigo());
    }

    // ------------------------------------------------------------------
    // Persistência (pela interface Repositorio)
    // ------------------------------------------------------------------

    @Test
    @DisplayName("salvar grava no repositório, e um novo gerenciador carrega os mesmos dados")
    void salvarECarregar() throws Exception {
        gerenciador.inscrever(CPF_ANA, semana.getCodigo());
        gerenciador.salvar();
        assertEquals(1, repositorio.getVezesSalvo());

        GerenciadorEventos reaberto = new GerenciadorEventos(repositorio);
        assertEquals(3, reaberto.listarPessoas().size());
        assertEquals(1, reaberto.buscarEvento("EV001").getQuantidadeConfirmadas());
    }
}
