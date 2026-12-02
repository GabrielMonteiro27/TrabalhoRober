package persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import modelo.Evento;
import modelo.EventoOnline;
import modelo.EventoPresencial;
import modelo.Inscricao;
import modelo.Organizador;
import modelo.Participante;

/**
 * Testes de {@link ExportadorCsv}: formato do arquivo, conteúdo e tratamento
 * de caracteres especiais.
 */
class ExportadorCsvTest {

    @TempDir
    Path pasta;

    private ExportadorCsv exportador;
    private EventoPresencial semana;
    private EventoOnline live;

    @BeforeEach
    void preparar() {
        exportador = new ExportadorCsv();
        Organizador carlos = new Organizador("Carlos Lima", "12345678900", "carlos@ifes.edu.br", "Coordenador");
        LocalDateTime data = LocalDateTime.of(2030, 12, 10, 19, 0);
        semana = new EventoPresencial("EV001", "Semana de Tecnologia", "Palestras", data, data.toLocalDate(),
                120, carlos, "Av. Principal, 1000", "Auditório B");
        live = new EventoOnline("EV002", "Live: Carreira; TI", "Bate-papo", data.plusDays(1),
                data.toLocalDate(), 200, carlos, "https://meet.exemplo.com/live", "Google Meet");

        Participante ana = new Participante("Ana Souza", "98765432100", "ana@email.com", "IFES");
        Participante bruno = new Participante("Bruno Costa", "11122233344", "bruno@email.com", "UFES");
        Inscricao daAna = new Inscricao(ana, semana, LocalDateTime.of(2030, 11, 23, 22, 8));
        semana.adicionarInscricao(daAna);
        semana.adicionarInscricao(new Inscricao(bruno, semana, LocalDateTime.of(2030, 11, 24, 9, 30)));
        daAna.registrarPresenca();
    }

    /** Lê o arquivo gerado como linhas de texto em UTF-8. */
    private List<String> ler(Path arquivo) throws Exception {
        return Files.readAllLines(arquivo, StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("Resumo de eventos: BOM, cabeçalho e uma linha por evento")
    void exportarEventos() throws Exception {
        Path arquivo = pasta.resolve(ExportadorCsv.ARQUIVO_EVENTOS);
        int total = exportador.exportarEventos(Arrays.asList(semana, live), arquivo.toString());
        List<String> linhas = ler(arquivo);

        assertEquals(2, total);
        assertEquals(3, linhas.size());
        assertTrue(linhas.get(0).startsWith("﻿Código;Título;Tipo"));
        assertEquals("EV001;Semana de Tecnologia;Presencial;10/12/2030 19:00;ABERTO;120;2;118;1;50,0%;"
                + "Carlos Lima;Av. Principal, 1000 — Auditório B", linhas.get(1));
    }

    @Test
    @DisplayName("Texto com ponto e vírgula vai entre aspas, para não quebrar as colunas")
    void campoComSeparadorVaiEntreAspas() throws Exception {
        Path arquivo = pasta.resolve("eventos.csv");
        exportador.exportarEventos(Arrays.asList(live), arquivo.toString());
        assertTrue(ler(arquivo).get(1).startsWith("EV002;\"Live: Carreira; TI\";Online;"));
    }

    @Test
    @DisplayName("Inscritos: uma linha por inscrito confirmado, com a presença")
    void exportarInscritos() throws Exception {
        Path arquivo = pasta.resolve(ExportadorCsv.nomeArquivoInscritos(semana));
        int total = exportador.exportarInscritos(semana, arquivo.toString());
        List<String> linhas = ler(arquivo);

        assertEquals("inscritos-EV001.csv", arquivo.getFileName().toString());
        assertEquals(2, total);
        assertEquals("﻿Nº;Nome;CPF;E-mail;Instituição;Data da inscrição;Presente", linhas.get(0));
        assertEquals("1;Ana Souza;987.654.321-00;ana@email.com;IFES;23/11/2030 22:08;Sim", linhas.get(1));
        assertEquals("2;Bruno Costa;111.222.333-44;bruno@email.com;UFES;24/11/2030 09:30;Não", linhas.get(2));
    }

    @Test
    @DisplayName("Inscrições canceladas não entram na lista de inscritos")
    void canceladasFicamDeFora() throws Exception {
        semana.getInscricoes().get(1).cancelar();
        Path arquivo = pasta.resolve("inscritos.csv");
        assertEquals(1, exportador.exportarInscritos(semana, arquivo.toString()));
        assertEquals(2, ler(arquivo).size());
    }

    @Test
    @DisplayName("escapar: aspas duplicadas, quebra de linha e proteção contra fórmula")
    void escapar() {
        assertEquals("texto simples", ExportadorCsv.escapar("texto simples"));
        assertEquals("\"a;b\"", ExportadorCsv.escapar("a;b"));
        assertEquals("\"Ele disse \"\"oi\"\"\"", ExportadorCsv.escapar("Ele disse \"oi\""));
        assertEquals("\"linha 1\nlinha 2\"", ExportadorCsv.escapar("linha 1\nlinha 2"));
        assertEquals("'=SOMA(A1:A2)", ExportadorCsv.escapar("=SOMA(A1:A2)"));
        assertEquals("", ExportadorCsv.escapar(null));
    }
}
