package org.mundiapolis.relevesservice.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.mundiapolis.relevesservice.entities.MonthlyStatement;
import org.mundiapolis.relevesservice.entities.StatementOperationLine;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
public class StatementPdfExporter {
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public byte[] exportPdf(MonthlyStatement statement) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 40, 36);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(15, 23, 42));
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(71, 85, 105));
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, new Color(15, 23, 42));
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(30, 41, 59));

            Paragraph title = new Paragraph("E-BANK — RELEVÉ BANCAIRE MENSUEL", titleFont);
            title.setSpacingAfter(4);
            doc.add(title);

            Paragraph meta = new Paragraph(
                    "Période : " + statement.getStatementMonth()
                            + "   |   Client ID : " + statement.getCustomerId()
                            + "   |   Type : " + (statement.getAccountType() != null ? statement.getAccountType() : "-")
                            + "\nCompte : " + statement.getAccountId()
                            + "   |   Généré le : " + (statement.getGeneratedAt() != null ? statement.getGeneratedAt().format(DT_FMT) : "-"),
                    subtitleFont);
            meta.setSpacingAfter(14);
            doc.add(meta);

            // Tableau récapitulatif des soldes et totaux
            PdfPTable summary = new PdfPTable(4);
            summary.setWidthPercentage(100);
            summary.setSpacingAfter(16);
            addHeaderCell(summary, "Solde d'ouverture", headerFont);
            addHeaderCell(summary, "Total Crédits", headerFont);
            addHeaderCell(summary, "Total Débits", headerFont);
            addHeaderCell(summary, "Solde de clôture", headerFont);

            addValueCell(summary, formatAmount(statement.getOpeningBalance()), boldFont);
            addValueCell(summary, "+ " + formatAmount(statement.getTotalCredits()), boldFont);
            addValueCell(summary, "- " + formatAmount(statement.getTotalDebits()), boldFont);
            addValueCell(summary, formatAmount(statement.getClosingBalance()), boldFont);
            doc.add(summary);

            // Tableau détaillé des opérations du mois
            Paragraph opsTitle = new Paragraph("Détail des opérations (" + statement.getOperationCount() + ")", boldFont);
            opsTitle.setSpacingAfter(6);
            doc.add(opsTitle);

            PdfPTable opsTable = new PdfPTable(new float[]{2.2f, 1.5f, 4.3f, 2.0f});
            opsTable.setWidthPercentage(100);
            addHeaderCell(opsTable, "Date", headerFont);
            addHeaderCell(opsTable, "Type", headerFont);
            addHeaderCell(opsTable, "Libellé", headerFont);
            addHeaderCell(opsTable, "Montant (MAD)", headerFont);

            for (StatementOperationLine op : statement.getOperations()) {
                addBodyCell(opsTable, op.getOperationDate() != null ? op.getOperationDate().format(DT_FMT) : "-", bodyFont);
                addBodyCell(opsTable, op.getType(), bodyFont);
                addBodyCell(opsTable, op.getDescription() != null ? op.getDescription() : "-", bodyFont);
                String prefix = "CREDIT".equalsIgnoreCase(op.getType()) ? "+ " : "- ";
                addBodyCell(opsTable, prefix + formatAmount(op.getAmount()), bodyFont);
            }

            doc.add(opsTable);
            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de la génération du PDF du relevé : " + e.getMessage(), e);
        }
    }

    public byte[] exportCsv(MonthlyStatement statement) {
        StringBuilder sb = new StringBuilder();
        sb.append("Mois;Compte;ClientId;SoldeOuverture;TotalCredits;TotalDebits;SoldeCloture\n");
        sb.append(statement.getStatementMonth()).append(';')
                .append(statement.getAccountId()).append(';')
                .append(statement.getCustomerId()).append(';')
                .append(statement.getOpeningBalance()).append(';')
                .append(statement.getTotalCredits()).append(';')
                .append(statement.getTotalDebits()).append(';')
                .append(statement.getClosingBalance()).append("\n\n");
        sb.append("Date;Type;Description;Montant\n");
        for (StatementOperationLine op : statement.getOperations()) {
            sb.append(op.getOperationDate() != null ? op.getOperationDate().format(DT_FMT) : "").append(';')
                    .append(op.getType()).append(';')
                    .append(op.getDescription() != null ? op.getDescription().replace(';', ',') : "").append(';')
                    .append(op.getAmount()).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private void addHeaderCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(new Color(15, 23, 42));
        cell.setPadding(7);
        cell.setHorizontalAlignment(Element.ALIGN_LEFT);
        table.addCell(cell);
    }

    private void addValueCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(new Color(241, 245, 249));
        cell.setPadding(7);
        table.addCell(cell);
    }

    private void addBodyCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(6);
        table.addCell(cell);
    }

    private String formatAmount(double amount) {
        return String.format(Locale.US, "%.2f MAD", amount);
    }
}
