package persistencia;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import excecao.SistemaEventosException;
import modelo.Evento;
import modelo.Inscricao;
import modelo.Participante;

/**
 * Exporta relatórios em CSV (RF15, extra), como na Tela 8 do documento:
 * <ul>
 *   <li><b>Resumo dos eventos</b> → {@code eventos.csv}, uma linha por evento;</li>
 *   <li><b>Inscritos de um evento</b> → {@code inscritos-CODIGO.csv}, uma linha por inscrito confirmado.</li>
 * </ul>
 * Os arquivos são feitos para abrir com duplo clique no Excel: ponto e vírgula como
 * separador, UTF-8 com BOM (acentos corretos) e uma primeira linha {@code sep=;}
 * que o Excel lê como instrução, sem mostrá-la. CPF sai formatado (texto) para o
 * Excel não apagar os zeros à esquerda.
 */
public class ExportadorCsv {

    private static final String SEPARADOR = ";";
    private static final String QUEBRA_LINHA = "\r\n";
    private static final DateTimeFormatter FORMATO_DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale PT_BR = new Locale("pt", "BR");

    private static final String CABECALHO_EVENTOS = String.join(SEPARADOR,
            "Código", "Título", "Tipo", "Data e hora", "Status", "Capacidade",
            "Inscritos confirmados", "Vagas restantes", "Presentes", "Taxa de presença");

    private static final String CABECALHO_INSCRITOS = String.join(SEPARADOR,
            "CPF", "Nome", "E-mail", "Instituição", "Data da inscrição", "Presente");

    private final String pasta;

    /** Grava na pasta onde o programa roda. */
    public ExportadorCsv() {
        this(".");
    }

    /**
     * @param pasta pasta onde os arquivos CSV serão gravados (criada se não existir)
     * @throws IllegalArgumentException se a pasta estiver vazia
     */
    public ExportadorCsv(String pasta) {
        if (pasta == null || pasta.trim().isEmpty()) {
            throw new IllegalArgumentException("A pasta não pode ficar vazia.");
        }
        this.pasta = pasta.trim();
    }

    /**
     * Gera {@code eventos.csv}: vagas e presença de cada evento, em ordem de data.
     * Se o arquivo já existir, é substituído.
     *
     * @param eventos eventos a exportar (a lista original não é alterada)
     * @return o arquivo gerado
     * @throws SistemaEventosException se não for possível gravar (por exemplo, arquivo aberto no Excel)
     */
    public File exportarEventos(List<Evento> eventos) throws SistemaEventosException {
        if (eventos == null) {
            throw new IllegalArgumentException("A lista de eventos não pode ser nula.");
        }
        List<Evento> ordenados = new ArrayList<>(eventos);
        ordenados.sort(null); // Evento implementa Comparable: ordem de data
        List<String> linhas = new ArrayList<>();
        for (Evento e : ordenados) {
            linhas.add(linhaEvento(e));
        }
        return gravar("eventos.csv", CABECALHO_EVENTOS, linhas);
    }

    /**
     * Gera {@code inscritos-CODIGO.csv} com os inscritos confirmados do evento,
     * em ordem alfabética de nome. Se o arquivo já existir, é substituído.
     *
     * @param evento evento cujos inscritos serão exportados
     * @return o arquivo gerado
     * @throws SistemaEventosException se não for possível gravar (por exemplo, arquivo aberto no Excel)
     */
    public File exportarInscritos(Evento evento) throws SistemaEventosException {
        if (evento == null) {
            throw new IllegalArgumentException("O evento não pode ser nulo.");
        }
        List<Inscricao> confirmadas = new ArrayList<>();
        for (Inscricao i : evento.getInscricoes()) {
            // confirmada = é a inscrição confirmada que o evento tem para esse participante
            if (evento.buscarInscricaoConfirmada(i.getParticipante()).filter(c -> c == i).isPresent()) {
                confirmadas.add(i);
            }
        }
        confirmadas.sort(Comparator.comparing(i -> i.getParticipante().getNome(), String.CASE_INSENSITIVE_ORDER));

        List<String> linhas = new ArrayList<>();
        for (Inscricao i : confirmadas) {
            linhas.add(linhaInscrito(i));
        }
        String codigoSeguro = evento.getCodigo().replaceAll("[^A-Za-z0-9_-]", "_");
        return gravar("inscritos-" + codigoSeguro + ".csv", CABECALHO_INSCRITOS, linhas);
    }

    /**
     * Escreve o arquivo: BOM, linha {@code sep=;}, cabeçalho e as linhas de dados.
     *
     * @param nomeArquivo nome do arquivo dentro da pasta
     * @param cabecalho   linha de títulos das colunas
     * @param linhas      linhas de dados
     * @return o arquivo gravado
     * @throws SistemaEventosException se ocorrer erro de gravação
     */
    private File gravar(String nomeArquivo, String cabecalho, List<String> linhas)
            throws SistemaEventosException {
        File dir = new File(pasta);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File arquivo = new File(dir, nomeArquivo);
        try (Writer saida = new OutputStreamWriter(new FileOutputStream(arquivo), StandardCharsets.UTF_8)) {
            saida.write('\uFEFF'); // BOM: o Excel reconhece o UTF-8 e mostra os acentos
            saida.write("sep=" + SEPARADOR + QUEBRA_LINHA); // separador de colunas, em qualquer idioma
            saida.write(cabecalho + QUEBRA_LINHA);
            for (String linha : linhas) {
                saida.write(linha + QUEBRA_LINHA);
            }
        } catch (IOException e) {
            throw new SistemaEventosException("Não foi possível gravar " + arquivo.getPath()
                    + ". Se ele estiver aberto no Excel, feche-o e tente de novo.");
        }
        return arquivo;
    }

    /**
     * @param e evento
     * @return a linha CSV do evento, sem a quebra de linha final
     */
    private String linhaEvento(Evento e) {
        int confirmados = e.getCapacidade() - e.getVagasDisponiveis();
        int presentes = 0;
        for (Inscricao i : e.getInscricoes()) {
            if (i.isPresente()) {
                presentes++;
            }
        }
        double taxa = confirmados == 0 ? 0.0 : presentes * 100.0 / confirmados;
        return String.join(SEPARADOR,
                campo(e.getCodigo()),
                campo(e.getTitulo()),
                campo(e.getTipo()),
                campo(e.getDataHora().format(FORMATO_DATA_HORA)),
                campo(String.valueOf(e.getStatus())),
                String.valueOf(e.getCapacidade()),
                String.valueOf(confirmados),
                String.valueOf(e.getVagasDisponiveis()),
                String.valueOf(presentes),
                String.format(PT_BR, "%.1f%%", taxa));
    }

    /**
     * @param i inscrição confirmada
     * @return a linha CSV do inscrito, sem a quebra de linha final
     */
    private String linhaInscrito(Inscricao i) {
        Participante p = i.getParticipante();
        return String.join(SEPARADOR,
                campo(p.getCpfFormatado()),
                campo(p.getNome()),
                campo(p.getEmail()),
                campo(p.getDetalhe()), // para participante, é a instituição
                campo(i.getData().format(FORMATO_DATA)),
                i.isPresente() ? "Sim" : "Não");
    }

    /**
     * Protege um texto para o CSV: se tiver separador, aspas ou quebra de linha,
     * coloca entre aspas e dobra as aspas internas.
     *
     * @param texto texto original
     * @return o texto pronto para o CSV
     */
    static String campo(String texto) {
        if (texto == null) {
            return "";
        }
        boolean precisaAspas = texto.contains(SEPARADOR) || texto.contains("\"")
                || texto.contains("\n") || texto.contains("\r");
        return precisaAspas ? "\"" + texto.replace("\"", "\"\"") + "\"" : texto;
    }

    /** @return por exemplo {@code ExportadorCsv{pasta='.'}} */
    @Override
    public String toString() {
        return "ExportadorCsv{pasta='" + pasta + "'}";
    }

    /**
     * Dois exportadores são iguais quando gravam na mesma pasta.
     *
     * @param obj objeto a comparar
     * @return {@code true} se a pasta for a mesma
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof ExportadorCsv)) return false;
        return pasta.equals(((ExportadorCsv) obj).pasta);
    }

    /** @return código hash coerente com {@link #equals(Object)} */
    @Override
    public int hashCode() {
        return Objects.hash(pasta);
    }
}
