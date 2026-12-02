package persistencia;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import modelo.Evento;
import modelo.Inscricao;
import modelo.Participante;

/**
 * Exporta relatórios em CSV, prontos para abrir no Excel, no LibreOffice ou no
 * Google Planilhas (RF15).
 * <p>
 * Usa ponto e vírgula como separador e grava em UTF-8 com BOM. É o formato que
 * o Excel em português abre direto, com as colunas separadas e os acentos
 * corretos. A vírgula não serve como separador porque, em português, ela é o
 * separador decimal (80,0%).
 */
public class ExportadorCsv {

    /** Separador de colunas. */
    public static final char SEPARADOR = ';';

    /** Nome do arquivo do resumo de eventos. */
    public static final String ARQUIVO_EVENTOS = "eventos.csv";

    /**
     * Marca invisível no início do arquivo que avisa ao Excel que o texto está
     * em UTF-8. Sem ela, os acentos aparecem trocados.
     */
    private static final String BOM = "﻿";

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    /**
     * Exporta uma linha por evento, com vagas e presença.
     *
     * @param eventos eventos a exportar, na ordem em que devem aparecer
     * @param caminho nome ou caminho do arquivo, por exemplo {@link #ARQUIVO_EVENTOS}
     * @return quantos eventos foram exportados
     * @throws IOException se não for possível gravar o arquivo
     */
    public int exportarEventos(List<Evento> eventos, String caminho) throws IOException {
        try (PrintWriter saida = abrir(caminho)) {
            escreverLinha(saida, "Código", "Título", "Tipo", "Data e hora", "Status", "Capacidade",
                    "Ocupadas", "Livres", "Presentes", "Taxa de presença", "Organizador", "Acesso");
            for (Evento evento : eventos) {
                escreverLinha(saida,
                        evento.getCodigo(),
                        evento.getTitulo(),
                        evento.getTipo(),
                        evento.getDataHora().format(Evento.FORMATO_DATA_HORA),
                        evento.getStatus().name(),
                        String.valueOf(evento.getCapacidade()),
                        String.valueOf(evento.getQuantidadeConfirmadas()),
                        String.valueOf(evento.getVagasDisponiveis()),
                        String.valueOf(evento.getQuantidadePresentes()),
                        String.format(PT_BR, "%.1f%%", evento.getTaxaPresenca() * 100),
                        evento.getOrganizador().getNome(),
                        evento.getInformacoesAcesso());
            }
            verificarErro(saida, caminho);
        }
        return eventos.size();
    }

    /**
     * Exporta os inscritos confirmados de um evento, com a presença. Serve, por
     * exemplo, como lista de presença impressa.
     *
     * @param evento  evento cujos inscritos serão exportados
     * @param caminho nome ou caminho do arquivo, por exemplo o de {@link #nomeArquivoInscritos(Evento)}
     * @return quantos inscritos foram exportados
     * @throws IOException se não for possível gravar o arquivo
     */
    public int exportarInscritos(Evento evento, String caminho) throws IOException {
        List<Inscricao> inscritos = evento.getInscricoesConfirmadas();
        try (PrintWriter saida = abrir(caminho)) {
            escreverLinha(saida, "Nº", "Nome", "CPF", "E-mail", "Instituição", "Data da inscrição", "Presente");
            int numero = 1;
            for (Inscricao inscricao : inscritos) {
                Participante participante = inscricao.getParticipante();
                escreverLinha(saida,
                        String.valueOf(numero),
                        participante.getNome(),
                        participante.getCpfFormatado(),
                        participante.getEmail(),
                        participante.getInstituicao(),
                        inscricao.getDataInscricao().format(Evento.FORMATO_DATA_HORA),
                        inscricao.isPresente() ? "Sim" : "Não");
                numero++;
            }
            verificarErro(saida, caminho);
        }
        return inscritos.size();
    }

    /**
     * @param evento evento exportado
     * @return o nome do arquivo de inscritos, por exemplo "inscritos-EV004.csv"
     */
    public static String nomeArquivoInscritos(Evento evento) {
        return "inscritos-" + evento.getCodigo() + ".csv";
    }

    /**
     * Prepara um valor para ir em uma célula do CSV.
     * <ul>
     *   <li>Valores com ponto e vírgula, aspas ou quebra de linha ficam entre
     *       aspas, e as aspas internas são duplicadas (padrão CSV).</li>
     *   <li>Valores que começam com =, +, - ou @ recebem um apóstrofo na frente,
     *       para o Excel não tratá-los como fórmula.</li>
     * </ul>
     *
     * @param valor texto original
     * @return o texto pronto para o CSV
     */
    public static String escapar(String valor) {
        if (valor == null || valor.isEmpty()) {
            return "";
        }
        String texto = valor;
        char primeiro = texto.charAt(0);
        if (primeiro == '=' || primeiro == '+' || primeiro == '-' || primeiro == '@') {
            texto = "'" + texto;
        }
        boolean precisaAspas = texto.indexOf(SEPARADOR) >= 0 || texto.indexOf('"') >= 0
                || texto.indexOf('\n') >= 0 || texto.indexOf('\r') >= 0;
        if (precisaAspas) {
            return "\"" + texto.replace("\"", "\"\"") + "\"";
        }
        return texto;
    }

    /**
     * Abre o arquivo para escrita em UTF-8 e grava o BOM.
     *
     * @param caminho nome ou caminho do arquivo
     * @return o escritor pronto para uso
     * @throws IOException se não for possível criar o arquivo
     */
    private PrintWriter abrir(String caminho) throws IOException {
        PrintWriter saida = new PrintWriter(new OutputStreamWriter(new FileOutputStream(caminho), StandardCharsets.UTF_8));
        saida.print(BOM);
        return saida;
    }

    /**
     * Escreve uma linha do CSV, terminada em \r\n, como manda o padrão do formato.
     *
     * @param saida  escritor do arquivo
     * @param campos valores das colunas, na ordem
     */
    private void escreverLinha(PrintWriter saida, String... campos) {
        StringBuilder linha = new StringBuilder();
        for (int i = 0; i < campos.length; i++) {
            if (i > 0) {
                linha.append(SEPARADOR);
            }
            linha.append(escapar(campos[i]));
        }
        saida.print(linha);
        saida.print("\r\n");
    }

    /**
     * O {@link PrintWriter} não lança exceção quando a gravação falha; ele só
     * marca o erro. Este método confere a marca e lança a exceção.
     *
     * @param saida   escritor do arquivo
     * @param caminho nome do arquivo, usado na mensagem
     * @throws IOException se houve erro de gravação
     */
    private void verificarErro(PrintWriter saida, String caminho) throws IOException {
        if (saida.checkError()) {
            throw new IOException("erro ao gravar " + caminho + ".");
        }
    }

    /** @return o nome da classe e o separador usado */
    @Override
    public String toString() {
        return "ExportadorCsv[separador=" + SEPARADOR + ", UTF-8 com BOM]";
    }

    /**
     * O exportador não guarda estado: qualquer {@code ExportadorCsv} é igual a outro.
     *
     * @param obj objeto a comparar
     * @return {@code true} se o outro objeto também for um {@code ExportadorCsv}
     */
    @Override
    public boolean equals(Object obj) {
        return obj != null && getClass() == obj.getClass();
    }

    /** @return o mesmo valor para todos os exportadores */
    @Override
    public int hashCode() {
        return ExportadorCsv.class.hashCode();
    }
}
