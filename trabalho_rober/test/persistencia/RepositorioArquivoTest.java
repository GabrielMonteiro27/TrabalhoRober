package persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import modelo.Evento;
import modelo.EventoPresencial;
import modelo.Inscricao;
import modelo.Organizador;
import modelo.Participante;

/**
 * Testes de {@link RepositorioArquivo}: grava e lê de verdade, numa pasta
 * temporária que o JUnit cria e apaga sozinho ({@link TempDir}).
 */
class RepositorioArquivoTest {

    @TempDir
    Path pasta;

    private RepositorioArquivo repositorioEm(String nome) {
        return new RepositorioArquivo(pasta.resolve(nome).toString());
    }

    @Test
    @DisplayName("Sem arquivo (primeira execução), carrega uma base vazia")
    void semArquivoDevolveBaseVazia() throws Exception {
        BaseDeDados base = repositorioEm("nao-existe.dat").carregar();
        assertTrue(base.getPessoas().isEmpty());
        assertTrue(base.getEventos().isEmpty());
        assertEquals("EV001", base.gerarCodigoEvento());
    }

    @Test
    @DisplayName("Salva e carrega pessoas, eventos, inscrições e o contador de códigos")
    void salvarECarregar() throws Exception {
        BaseDeDados base = new BaseDeDados();
        Organizador carlos = new Organizador("Carlos Lima", "12345678900", "carlos@ifes.edu.br", "Coordenador");
        Participante ana = new Participante("Ana Souza", "98765432100", "ana@email.com", "IFES");
        base.getPessoas().put(carlos.getCpf(), carlos);
        base.getPessoas().put(ana.getCpf(), ana);
        LocalDateTime data = LocalDateTime.now().plusDays(10);
        Evento evento = new EventoPresencial(base.gerarCodigoEvento(), "Semana de Tecnologia", "Palestras",
                data, data.toLocalDate(), 10, carlos, "Av. Principal, 1000", "Auditório B");
        evento.adicionarInscricao(new Inscricao(ana, evento, LocalDateTime.now()));
        base.getEventos().add(evento);

        RepositorioArquivo repositorio = repositorioEm("dados.dat");
        repositorio.salvar(base);
        BaseDeDados carregada = repositorio.carregar();

        assertEquals(base, carregada);
        assertEquals(1, carregada.getEventos().get(0).getQuantidadeConfirmadas());
        assertEquals("EV002", carregada.gerarCodigoEvento());
    }

    @Test
    @DisplayName("Depois de carregar, a inscrição aponta para o MESMO objeto da lista de pessoas")
    void mesmoObjetoDepoisDeCarregar() throws Exception {
        BaseDeDados base = new BaseDeDados();
        Organizador carlos = new Organizador("Carlos Lima", "12345678900", "carlos@ifes.edu.br", "Coordenador");
        Participante ana = new Participante("Ana Souza", "98765432100", "ana@email.com", "IFES");
        base.getPessoas().put(ana.getCpf(), ana);
        LocalDateTime data = LocalDateTime.now().plusDays(10);
        Evento evento = new EventoPresencial("EV001", "Semana", "Palestras", data, data.toLocalDate(), 10,
                carlos, "Av. Principal, 1000", "Auditório B");
        evento.adicionarInscricao(new Inscricao(ana, evento, LocalDateTime.now()));
        base.getEventos().add(evento);

        RepositorioArquivo repositorio = repositorioEm("dados.dat");
        repositorio.salvar(base);
        BaseDeDados carregada = repositorio.carregar();

        Participante anaDaLista = (Participante) carregada.getPessoas().get("98765432100");
        Participante anaDaInscricao = carregada.getEventos().get(0).getInscricoes().get(0).getParticipante();
        assertSame(anaDaLista, anaDaInscricao);
    }

    @Test
    @DisplayName("Arquivo corrompido lança IOException com mensagem clara")
    void arquivoCorrompido() throws Exception {
        Path arquivo = pasta.resolve("corrompido.dat");
        Files.write(arquivo, "isto não é um arquivo do sistema".getBytes(StandardCharsets.UTF_8));
        IOException erro = assertThrows(IOException.class,
                () -> new RepositorioArquivo(arquivo.toString()).carregar());
        assertTrue(erro.getMessage().contains("corrompido"));
    }
}
