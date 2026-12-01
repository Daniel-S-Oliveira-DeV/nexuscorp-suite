package br.com.nexuscorp.server.service;

import br.com.nexuscorp.server.domain.entity.EmprestimoAtivo;
import br.com.nexuscorp.server.exception.BusinessException;
import br.com.nexuscorp.shared.dto.CmdbContracts.ChecklistItem;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class QrCodePdfService {

    private static final DateTimeFormatter FMT_DATA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    public byte[] gerarQrCodePng(String conteudo, int tamanhoPx) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            Map<EncodeHintType, Object> hints = Map.of(
                    EncodeHintType.CHARACTER_SET, "UTF-8",
                    EncodeHintType.MARGIN, 1
            );
            BitMatrix matrix = writer.encode(conteudo, BarcodeFormat.QR_CODE, tamanhoPx, tamanhoPx, hints);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("QR_GENERATION_ERROR", "Falha ao gerar QR Code: " + ex.getMessage());
        }
    }

    public byte[] gerarEtiquetaQrPdf(String titulo, String codigoExibicao, String subtitulo, String conteudoQr) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Rectangle etiqueta = new Rectangle(280, 160);
            Document doc = new Document(etiqueta, 12, 12, 10, 10);
            PdfWriter.getInstance(doc, out);
            doc.open();

            PdfPTable table = new PdfPTable(new float[]{1.1f, 1.9f});
            table.setWidthPercentage(100);

            Image qrImg = Image.getInstance(gerarQrCodePng(conteudoQr, 180));
            qrImg.scaleToFit(95, 95);
            PdfPCell qrCell = new PdfPCell(qrImg, false);
            qrCell.setBorder(Rectangle.NO_BORDER);
            qrCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            table.addCell(qrCell);

            Font fBrand = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, new Color(40, 80, 160));
            Font fTitle = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
            Font fCode = FontFactory.getFont(FontFactory.COURIER_BOLD, 11, Color.DARK_GRAY);
            Font fSub = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY);

            PdfPCell infoCell = new PdfPCell();
            infoCell.setBorder(Rectangle.NO_BORDER);
            infoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            infoCell.addElement(new Paragraph("NEXUSCORP PATRIMÔNIO", fBrand));
            infoCell.addElement(new Paragraph(titulo, fTitle));
            infoCell.addElement(new Paragraph(codigoExibicao, fCode));
            if (subtitulo != null && !subtitulo.isBlank()) {
                infoCell.addElement(new Paragraph(subtitulo, fSub));
            }
            table.addCell(infoCell);

            doc.add(table);
            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("PDF_ETIQUETA_ERROR", "Falha ao gerar etiqueta PDF: " + ex.getMessage());
        }
    }

    public byte[] gerarTermoCautelaPdf(EmprestimoAtivo emp, List<ChecklistItem> checklistRetirada) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 40, 40, 40, 40);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font fHeader = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(25, 55, 110));
            Font fSub = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.DARK_GRAY);
            Font fLabel = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
            Font fBody = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);

            Paragraph header = new Paragraph("TERMO DE RESPONSABILIDADE E CAUTELA DE PATRIMÔNIO", fHeader);
            header.setAlignment(Element.ALIGN_CENTER);
            header.setSpacingAfter(6);
            doc.add(header);

            Paragraph termoNum = new Paragraph("Documento Nº " + emp.getCodigoTermo(), fSub);
            termoNum.setAlignment(Element.ALIGN_CENTER);
            termoNum.setSpacingAfter(18);
            doc.add(termoNum);

            PdfPTable dados = new PdfPTable(new float[]{1.4f, 3.6f});
            dados.setWidthPercentage(100);
            dados.setSpacingAfter(14);
            addLinhaDados(dados, "Equipamento:", emp.getAtivo().getNome() + " (" + emp.getAtivo().getCodigoPatrimonio() + ")", fLabel, fBody);
            addLinhaDados(dados, "Marca / Modelo:", safe(emp.getAtivo().getMarca()) + " / " + safe(emp.getAtivo().getModelo()), fLabel, fBody);
            addLinhaDados(dados, "Nº de Série:", safe(emp.getAtivo().getNumeroSerie()), fLabel, fBody);
            addLinhaDados(dados, "Responsável (Retirada):", emp.getUsuarioSolicitante().getNome() + " (" + emp.getUsuarioSolicitante().getEmail() + ")", fLabel, fBody);
            addLinhaDados(dados, "Entregue por:", emp.getUsuarioEntrega().getNome(), fLabel, fBody);
            addLinhaDados(dados, "Data de Retirada:", FMT_DATA_HORA.format(emp.getRetiradoEm()), fLabel, fBody);
            addLinhaDados(dados, "Devolução Prevista:", FMT_DATA_HORA.format(emp.getPrevistoDevolucaoEm()), fLabel, fBody);
            doc.add(dados);

            Paragraph pCheck = new Paragraph("Checklist de Conferência na Retirada", fSub);
            pCheck.setSpacingAfter(8);
            doc.add(pCheck);

            PdfPTable checkTable = new PdfPTable(new float[]{2.5f, 0.8f, 2.7f});
            checkTable.setWidthPercentage(100);
            checkTable.setSpacingAfter(16);
            addCabecalhoTabela(checkTable, "Item Verificado", "Status", "Observação");
            for (ChecklistItem item : checklistRetirada) {
                checkTable.addCell(new Phrase(item.item(), fBody));
                checkTable.addCell(new Phrase(item.ok() ? "OK" : "AVARIA", fBody));
                checkTable.addCell(new Phrase(safe(item.observacao()), fBody));
            }
            doc.add(checkTable);

            Paragraph clausula = new Paragraph(
                    "Declaro ter recebido o equipamento acima descrito nas condições registradas no checklist, "
                    + "comprometendo-me a zelar pela sua guarda, conservação e devolução no prazo estabelecido.",
                    fBody
            );
            clausula.setSpacingAfter(36);
            doc.add(clausula);

            PdfPTable assinaturas = new PdfPTable(2);
            assinaturas.setWidthPercentage(100);
            assinaturas.addCell(celulaAssinatura(emp.getUsuarioSolicitante().getNome() + "\nSolicitante / Portador", fBody));
            assinaturas.addCell(celulaAssinatura(emp.getUsuarioEntrega().getNome() + "\nResponsável pela Entrega", fBody));
            doc.add(assinaturas);

            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("PDF_CAUTELA_ERROR", "Falha ao gerar Termo de Cautela: " + ex.getMessage());
        }
    }

    private void addLinhaDados(PdfPTable table, String label, String valor, Font fLabel, Font fBody) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, fLabel));
        c1.setBackgroundColor(new Color(240, 244, 248));
        c1.setPadding(6);
        PdfPCell c2 = new PdfPCell(new Phrase(valor, fBody));
        c2.setPadding(6);
        table.addCell(c1);
        table.addCell(c2);
    }

    private void addCabecalhoTabela(PdfPTable table, String... colunas) {
        Font fCol = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
        for (String col : colunas) {
            PdfPCell cell = new PdfPCell(new Phrase(col, fCol));
            cell.setBackgroundColor(new Color(40, 80, 140));
            cell.setPadding(6);
            table.addCell(cell);
        }
    }

    private PdfPCell celulaAssinatura(String texto, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase("____________________________________\n" + texto, font));
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPaddingTop(16);
        return cell;
    }

    private String safe(String v) {
        return (v == null || v.isBlank()) ? "-" : v;
    }
}