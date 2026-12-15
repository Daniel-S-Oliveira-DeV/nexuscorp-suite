package br.com.nexuscorp.server.service;

import br.com.nexuscorp.server.exception.BusinessException;
import br.com.nexuscorp.server.repository.AnalyticsQueryRepository;
import br.com.nexuscorp.shared.dto.AnalyticsContracts.*;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class AnalyticsService {

    private static final DateTimeFormatter FMT_DATA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    private final AnalyticsQueryRepository analyticsRepository;

    public AnalyticsService(AnalyticsQueryRepository analyticsRepository) {
        this.analyticsRepository = analyticsRepository;
    }

    @Transactional(readOnly = true)
    public DashboardAnalyticsResponse obterDashboard(Instant inicio, Instant fim) {
        Instant fimRef = fim != null ? fim : Instant.now();
        Instant inicioRef = inicio != null ? inicio : fimRef.minus(Duration.ofDays(30));
        if (!fimRef.isAfter(inicioRef)) {
            throw new BusinessException("PERIODO_INVALIDO", "O período final deve ser posterior ao inicial.");
        }

        AnalyticsQueryRepository.SlaCsatStats itsm = analyticsRepository.buscarStatsItsm(inicioRef, fimRef);
        AnalyticsQueryRepository.ReservaTotaisStats reservas = analyticsRepository.buscarTotaisReservas(inicioRef, fimRef);
        List<OcupacaoEspacoMetric> ocupacaoSalas = analyticsRepository.buscarOcupacaoPorEspaco(inicioRef, fimRef);
        List<UsoAtivoMovelMetric> usoMoveis = analyticsRepository.buscarUsoAtivosMoveis(inicioRef, fimRef);
        List<SaudeAtivoMetric> saudeAtivos = analyticsRepository.buscarSaudeAtivosCriticos(15);

        double taxaSla = itsm.totalResolvidos() > 0
                ? arredondar((itsm.dentroSla() * 100.0) / itsm.totalResolvidos())
                : 100.0;
        double mediaCsat = arredondar(itsm.mediaCsat());
        double ocupacaoMedia = ocupacaoSalas.isEmpty()
                ? 0.0
                : arredondar(ocupacaoSalas.stream().mapToDouble(OcupacaoEspacoMetric::taxaOcupacaoPercent).average().orElse(0.0));

        return new DashboardAnalyticsResponse(
                inicioRef,
                fimRef,
                itsm.totalChamados(),
                itsm.totalResolvidos(),
                itsm.dentroSla(),
                taxaSla,
                mediaCsat,
                itsm.totalCsat(),
                reservas.totalReservas(),
                reservas.totalNoShows(),
                ocupacaoMedia,
                ocupacaoSalas,
                usoMoveis,
                saudeAtivos
        );
    }

    @Transactional(readOnly = true)
    public byte[] exportarRelatorioPdf(Instant inicio, Instant fim) {
        DashboardAnalyticsResponse d = obterDashboard(inicio, fim);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font fTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(25, 55, 110));
            Font fSecao = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, new Color(40, 80, 140));
            Font fSub = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);
            Font fBody = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.BLACK);

            Paragraph titulo = new Paragraph("NEXUSCORP SUITE — RELATÓRIO GERENCIAL ITSM / CMDB / IWMS", fTitulo);
            titulo.setAlignment(Element.ALIGN_CENTER);
            doc.add(titulo);

            Paragraph periodo = new Paragraph(
                    "Período analisado: " + FMT_DATA.format(d.periodoInicio()) + " até " + FMT_DATA.format(d.periodoFim()),
                    fSub
            );
            periodo.setAlignment(Element.ALIGN_CENTER);
            periodo.setSpacingAfter(16);
            doc.add(periodo);

            // 1) Resumo Executivo
            doc.add(new Paragraph("1. Indicadores Executivos", fSecao));
            PdfPTable kpi = new PdfPTable(new float[]{2.5f, 1.5f});
            kpi.setWidthPercentage(100);
            kpi.setSpacingBefore(6);
            kpi.setSpacingAfter(14);
            addKpiRow(kpi, "Total de Chamados no Período", String.valueOf(d.totalChamados()), fBody);
            addKpiRow(kpi, "Chamados Resolvidos / Encerrados", String.valueOf(d.chamadosResolvidosOuEncerrados()), fBody);
            addKpiRow(kpi, "Taxa de Cumprimento de SLA", d.taxaSlaCumpridoPercent() + "%", fBody);
            addKpiRow(kpi, "Média CSAT (Satisfação)", d.mediaCsat() + " / 5.0 (" + d.totalAvaliacoesCsat() + " avaliações)", fBody);
            addKpiRow(kpi, "Total de Reservas / No-Shows", d.totalReservasPeriodo() + " reservas (" + d.totalNoShows() + " no-shows)", fBody);
            addKpiRow(kpi, "Ocupação Média das Salas", d.taxaOcupacaoMediaSalasPercent() + "%", fBody);
            doc.add(kpi);

            // 2) Ocupação de Salas
            doc.add(new Paragraph("2. Taxa de Ocupação por Espaço", fSecao));
            PdfPTable tSalas = new PdfPTable(new float[]{1.2f, 2.5f, 1.0f, 1.1f, 1.2f});
            tSalas.setWidthPercentage(100);
            tSalas.setSpacingBefore(6);
            tSalas.setSpacingAfter(14);
            addPdfHeader(tSalas, "Código", "Espaço", "Reservas", "Horas", "Ocupação %");
            for (OcupacaoEspacoMetric m : d.ocupacaoPorEspaco()) {
                tSalas.addCell(new Phrase(m.espacoCodigo(), fBody));
                tSalas.addCell(new Phrase(m.espacoNome(), fBody));
                tSalas.addCell(new Phrase(String.valueOf(m.totalReservas()), fBody));
                tSalas.addCell(new Phrase(String.valueOf(m.horasOcupadas()), fBody));
                tSalas.addCell(new Phrase(m.taxaOcupacaoPercent() + "%", fBody));
            }
            doc.add(tSalas);

            // 3) Saúde dos Ativos Críticos
            doc.add(new Paragraph("3. Saúde dos Ativos (Ranking de Incidentes)", fSecao));
            PdfPTable tAtivos = new PdfPTable(new float[]{1.4f, 2.6f, 1.3f, 1.0f, 1.0f});
            tAtivos.setWidthPercentage(100);
            tAtivos.setSpacingBefore(6);
            addPdfHeader(tAtivos, "Patrimônio", "Ativo", "Estado", "Online", "Incidentes");
            for (SaudeAtivoMetric a : d.saudeAtivosCriticos()) {
                tAtivos.addCell(new Phrase(a.codigoPatrimonio(), fBody));
                tAtivos.addCell(new Phrase(a.nome(), fBody));
                tAtivos.addCell(new Phrase(a.estado(), fBody));
                tAtivos.addCell(new Phrase(a.onlineStatus() ? "ONLINE" : "OFFLINE", fBody));
                tAtivos.addCell(new Phrase(String.valueOf(a.totalIncidentes()), fBody));
            }
            doc.add(tAtivos);

            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("ANALYTICS_PDF_ERROR", "Falha ao gerar relatório PDF: " + ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public byte[] exportarRelatorioExcel(Instant inicio, Instant fim) {
        DashboardAnalyticsResponse d = obterDashboard(inicio, fim);
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle headerStyle = criarEstiloCabecalhoExcel(wb);

            // Aba 1: Resumo Executivo
            Sheet sResumo = wb.createSheet("Resumo Executivo");
            escreverCabecalhoExcel(sResumo, headerStyle, "Indicador", "Valor");
            Object[][] kpis = {
                    {"Período Início", FMT_DATA.format(d.periodoInicio())},
                    {"Período Fim", FMT_DATA.format(d.periodoFim())},
                    {"Total de Chamados", d.totalChamados()},
                    {"Chamados Resolvidos/Encerrados", d.chamadosResolvidosOuEncerrados()},
                    {"Chamados Dentro do SLA", d.chamadosDentroSla()},
                    {"Taxa SLA Cumprido (%)", d.taxaSlaCumpridoPercent()},
                    {"Média CSAT (1-5)", d.mediaCsat()},
                    {"Total Avaliações CSAT", d.totalAvaliacoesCsat()},
                    {"Total Reservas", d.totalReservasPeriodo()},
                    {"Total No-Shows", d.totalNoShows()},
                    {"Ocupação Média Salas (%)", d.taxaOcupacaoMediaSalasPercent()}
            };
            for (int i = 0; i < kpis.length; i++) {
                Row row = sResumo.createRow(i + 1);
                row.createCell(0).setCellValue(String.valueOf(kpis[i][0]));
                row.createCell(1).setCellValue(String.valueOf(kpis[i][1]));
            }
            autoSize(sResumo, 2);

            // Aba 2: Ocupação Salas
            Sheet sSalas = wb.createSheet("Ocupacao Salas");
            escreverCabecalhoExcel(sSalas, headerStyle, "Código", "Nome", "Reservas", "Horas Ocupadas", "Taxa Ocupação (%)");
            int rIdx = 1;
            for (OcupacaoEspacoMetric m : d.ocupacaoPorEspaco()) {
                Row row = sSalas.createRow(rIdx++);
                row.createCell(0).setCellValue(m.espacoCodigo());
                row.createCell(1).setCellValue(m.espacoNome());
                row.createCell(2).setCellValue(m.totalReservas());
                row.createCell(3).setCellValue(m.horasOcupadas());
                row.createCell(4).setCellValue(m.taxaOcupacaoPercent());
            }
            autoSize(sSalas, 5);

            // Aba 3: Ativos Móveis
            Sheet sMoveis = wb.createSheet("Ativos Moveis");
            escreverCabecalhoExcel(sMoveis, headerStyle, "Patrimônio", "Ativo", "Reservas", "Empréstimos (Cautela)");
            rIdx = 1;
            for (UsoAtivoMovelMetric m : d.usoAtivosMoveis()) {
                Row row = sMoveis.createRow(rIdx++);
                row.createCell(0).setCellValue(m.codigoPatrimonio());
                row.createCell(1).setCellValue(m.nome());
                row.createCell(2).setCellValue(m.totalReservas());
                row.createCell(3).setCellValue(m.totalEmprestimos());
            }
            autoSize(sMoveis, 4);

            // Aba 4: Saúde de Ativos
            Sheet sSaude = wb.createSheet("Saude Ativos");
            escreverCabecalhoExcel(sSaude, headerStyle, "Patrimônio", "Ativo", "Estado", "Online", "Incidentes Acumulados");
            rIdx = 1;
            for (SaudeAtivoMetric a : d.saudeAtivosCriticos()) {
                Row row = sSaude.createRow(rIdx++);
                row.createCell(0).setCellValue(a.codigoPatrimonio());
                row.createCell(1).setCellValue(a.nome());
                row.createCell(2).setCellValue(a.estado());
                row.createCell(3).setCellValue(a.onlineStatus() ? "ONLINE" : "OFFLINE");
                row.createCell(4).setCellValue(a.totalIncidentes());
            }
            autoSize(sSaude, 5);

            wb.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("ANALYTICS_EXCEL_ERROR", "Falha ao gerar planilha Excel: " + ex.getMessage());
        }
    }

    private void addKpiRow(PdfPTable table, String label, String value, Font font) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, font));
        c1.setBackgroundColor(new Color(242, 246, 250));
        c1.setPadding(5);
        PdfPCell c2 = new PdfPCell(new Phrase(value, font));
        c2.setPadding(5);
        table.addCell(c1);
        table.addCell(c2);
    }

    private void addPdfHeader(PdfPTable table, String... cols) {
        Font fHead = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
        for (String col : cols) {
            PdfPCell c = new PdfPCell(new Phrase(col, fHead));
            c.setBackgroundColor(new Color(40, 80, 140));
            c.setPadding(5);
            table.addCell(c);
        }
    }

    private CellStyle criarEstiloCabecalhoExcel(XSSFWorkbook wb) {
        CellStyle style = wb.createCellStyle();
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        org.apache.poi.ss.usermodel.Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        return style;
    }

    private void escreverCabecalhoExcel(Sheet sheet, CellStyle style, String... cols) {
        Row row = sheet.createRow(0);
        for (int i = 0; i < cols.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(cols[i]);
            cell.setCellStyle(style);
        }
    }

    private void autoSize(Sheet sheet, int cols) {
        for (int i = 0; i < cols; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private double arredondar(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}