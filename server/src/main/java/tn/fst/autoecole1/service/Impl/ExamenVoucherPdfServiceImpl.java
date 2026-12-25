package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Enum.TypeExamen;
import tn.fst.autoecole1.Entity.Examen;
import tn.fst.autoecole1.Entity.InscriptionExamen;
import tn.fst.autoecole1.Entity.Utilisateur;

import java.awt.Color;
import java.io.ByteArrayOutputStream;

import static tn.fst.autoecole1.service.Impl.VoucherPdfServiceImpl.*;

/**
 * Convocation PDF à un examen (code ou conduite) confirmé, même charte que le voucher de séance.
 * QR code : "EduCar examen=<référence>;inscription=<id>;session=<id>".
 */
@Service
public class ExamenVoucherPdfServiceImpl implements ExamenVoucherPdfService {

    /** Heure de présentation conseillée avant le début de l'examen. */
    private static final int AVANCE_MINUTES = 30;

    /** Assemble la page A4 (en-tête, bande, corps, pied de page) et renvoie le contenu du PDF. */
    @Override
    public byte[] generate(InscriptionExamen inscription) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 40, 40, 36, 36);
            PdfWriter.getInstance(document, output);
            document.addTitle("Convocation EduCar " + reference(inscription.getId()));
            document.addCreator("EduCar");
            document.open();

            document.add(header(inscription));
            document.add(laneStripe());
            document.add(body(inscription));
            document.add(footer(inscription));

            document.close();
            return output.toByteArray();
        } catch (Exception exception) {
            throw new IllegalStateException("Impossible de generer la convocation PDF.", exception);
        }
    }

    /** Référence de la convocation, par exemple EXAM-00000012. */
    public static String reference(Integer inscriptionId) {
        return "EXAM-" + String.format("%08d", inscriptionId);
    }

    /** Texte encodé dans le QR code de la convocation. */
    static String qrContent(InscriptionExamen inscription) {
        return "EduCar examen=" + reference(inscription.getId())
                + ";inscription=" + inscription.getId()
                + ";session=" + inscription.getExamen().getId();
    }

    // ------------------------------------------------------------------ Blocs

    /** En-tête : logo, type d'examen, référence et mention « CONFIRMÉE ». */
    private PdfPTable header(InscriptionExamen inscription) {
        PdfPTable table = new PdfPTable(new float[]{3f, 2f});
        table.setWidthPercentage(100);

        Paragraph brand = new Paragraph();
        brand.add(new Chunk("Edu", F_BRAND));
        brand.add(new Chunk("Car", F_BRAND_RED));
        PdfPCell left = cell(ANTHRACITE, 18, 22);
        left.addElement(brand);
        Paragraph sub = new Paragraph("CONVOCATION À L'EXAMEN " + typeTitre(inscription.getExamen()), F_HEADER_SUB);
        sub.setSpacingBefore(2);
        left.addElement(sub);
        table.addCell(left);

        PdfPCell right = cell(ANTHRACITE, 18, 22);
        right.setVerticalAlignment(Element.ALIGN_MIDDLE);
        Paragraph ref = new Paragraph(reference(inscription.getId()), F_HEADER_REF);
        ref.setAlignment(Element.ALIGN_RIGHT);
        right.addElement(ref);
        Paragraph statut = new Paragraph();
        statut.setAlignment(Element.ALIGN_RIGHT);
        statut.setSpacingBefore(6);
        statut.add(new Chunk("CONFIRMÉE",
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, new Color(134, 239, 172))));
        right.addElement(statut);
        table.addCell(right);
        return table;
    }

    /** Corps : à gauche l'examen et le candidat, à droite le QR code et la référence. */
    private PdfPTable body(InscriptionExamen inscription) throws Exception {
        Examen examen = inscription.getExamen();
        PdfPTable layout = new PdfPTable(new float[]{1.65f, 1f});
        layout.setWidthPercentage(100);

        // Colonne gauche : examen + candidat
        PdfPCell left = new PdfPCell();
        left.setBorder(Rectangle.NO_BORDER);
        left.setPaddingRight(14);

        PdfPTable carteExamen = card();
        PdfPCell e = cardCell();
        e.addElement(section("VOTRE EXAMEN"));
        Paragraph date = new Paragraph(capitalize(examen.getDateExamen().format(DATE_FORMAT)), F_BIG_DATE);
        date.setSpacingBefore(4);
        e.addElement(date);
        e.addElement(new Paragraph(examen.getDateExamen().format(TIME_FORMAT), F_BIG_TIME));
        PdfPTable details = new PdfPTable(2);
        details.setWidthPercentage(100);
        details.addCell(plain(keyValue("Épreuve", typeLibelle(examen))));
        details.addCell(plain(keyValue("Présentation",
                "Dès " + examen.getDateExamen().minusMinutes(AVANCE_MINUTES).format(TIME_FORMAT))));
        e.addElement(details);
        e.addElement(keyValue("Lieu de l'examen", safe(examen.getLieu())));
        carteExamen.addCell(e);
        left.addElement(carteExamen);

        PdfPTable carteCandidat = card();
        carteCandidat.setSpacingBefore(12);
        PdfPCell c = cardCell();
        c.addElement(section("CANDIDAT"));
        Utilisateur user = inscription.getEleve().getUtilisateur();
        PdfPTable infos = new PdfPTable(2);
        infos.setWidthPercentage(100);
        infos.addCell(plain(keyValue("Nom", safe(user.getNom()))));
        infos.addCell(plain(keyValue("Téléphone", safe(user.getTelephone()))));
        infos.addCell(plain(keyValue("Email", safe(user.getEmail()))));
        infos.addCell(plain(keyValue("Formation", inscription.getEleve().getFormation() == null
                ? "Non renseignée" : safe(inscription.getEleve().getFormation().getNom()))));
        c.addElement(infos);
        carteCandidat.addCell(c);
        left.addElement(carteCandidat);
        layout.addCell(left);

        // Colonne droite : QR code + référence
        PdfPCell right = new PdfPCell();
        right.setBorder(Rectangle.BOX);
        right.setBorderColor(GRIS_BORD);
        right.setBorderWidth(1f);
        right.setBackgroundColor(GRIS_FOND);
        right.setPadding(16);

        Paragraph qrTitle = section("CONTRÔLE À L'ENTRÉE");
        qrTitle.setAlignment(Element.ALIGN_CENTER);
        right.addElement(qrTitle);

        Image qr = Image.getInstance(qrPng(qrContent(inscription)));
        qr.scaleToFit(150, 150);
        qr.setAlignment(Element.ALIGN_CENTER);
        qr.setSpacingBefore(6);
        right.addElement(qr);

        Paragraph refLabel = new Paragraph("Référence de convocation", F_LABEL);
        refLabel.setAlignment(Element.ALIGN_CENTER);
        refLabel.setSpacingBefore(6);
        right.addElement(refLabel);

        PdfPTable refBox = new PdfPTable(1);
        refBox.setWidthPercentage(96);
        PdfPCell refCell = new PdfPCell(new Phrase(reference(inscription.getId()),
                FontFactory.getFont(FontFactory.COURIER_BOLD, 16, ANTHRACITE)));
        refCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        refCell.setBackgroundColor(Color.WHITE);
        refCell.setBorderColor(ROUGE);
        refCell.setBorderWidth(1.5f);
        refCell.setPaddingTop(8);
        refCell.setPaddingBottom(11);
        refBox.addCell(refCell);
        refBox.setSpacingBefore(4);
        right.addElement(refBox);

        Paragraph hint = new Paragraph(
                "Présentez ce QR code et votre pièce d'identité à l'accueil de l'examen.", F_SMALL);
        hint.setAlignment(Element.ALIGN_CENTER);
        hint.setSpacingBefore(10);
        right.addElement(hint);
        layout.addCell(right);
        return layout;
    }

    /** Pied de page : conseils avant l'examen (selon son type) et référence. */
    private PdfPTable footer(InscriptionExamen inscription) {
        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(100);
        PdfPCell c = cell(ROUGE_SOFT, 12, 14);
        c.setBorder(Rectangle.LEFT);
        c.setBorderColorLeft(ROUGE);
        c.setBorderWidthLeft(3f);
        c.addElement(new Paragraph("À savoir avant votre examen", F_SMALL_BOLD));
        c.addElement(bullet("Présentez-vous au lieu indiqué au moins " + AVANCE_MINUTES
                + " minutes avant l'heure de l'examen."));
        c.addElement(bullet("Munissez-vous de votre carte d'identité nationale (ou passeport) en cours de validité."));
        c.addElement(bullet("Gardez cette convocation sur votre téléphone ou imprimée : elle peut vous être demandée à l'entrée."));
        if (inscription.getExamen().getTypeExamen() == TypeExamen.conduite) {
            c.addElement(bullet("Le véhicule d'examen est fourni par l'auto-école : votre moniteur vous accompagne."));
        } else {
            c.addElement(bullet("Téléphone éteint pendant toute la durée de l'épreuve."));
        }
        table.addCell(c);

        PdfPTable meta = new PdfPTable(2);
        meta.setWidthPercentage(100);
        meta.setSpacingBefore(10);
        PdfPCell l = new PdfPCell(new Phrase("EduCar - Auto-école", F_SMALL));
        l.setBorder(Rectangle.NO_BORDER);
        PdfPCell r = new PdfPCell(new Phrase("Réf. " + reference(inscription.getId()), F_SMALL));
        r.setBorder(Rectangle.NO_BORDER);
        r.setHorizontalAlignment(Element.ALIGN_RIGHT);
        meta.addCell(l);
        meta.addCell(r);

        PdfPTable wrapper = new PdfPTable(1);
        wrapper.setWidthPercentage(100);
        wrapper.setSpacingBefore(16);
        PdfPCell w1 = new PdfPCell(table);
        w1.setBorder(Rectangle.NO_BORDER);
        PdfPCell w2 = new PdfPCell(meta);
        w2.setBorder(Rectangle.NO_BORDER);
        wrapper.addCell(w1);
        wrapper.addCell(w2);
        return wrapper;
    }

    // ------------------------------------------------------------------ Outils

    /** Cellule sans bordure ni marge. */
    private static PdfPCell plain(Element content) {
        PdfPCell c = new PdfPCell();
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(0);
        c.addElement(content);
        return c;
    }

    /** Type d'examen pour le titre de la convocation. */
    private static String typeTitre(Examen examen) {
        return examen.getTypeExamen() == TypeExamen.conduite ? "DE CONDUITE" : "DU CODE";
    }

    /** Type d'examen en toutes lettres. */
    private static String typeLibelle(Examen examen) {
        return examen.getTypeExamen() == TypeExamen.conduite ? "Conduite" : "Code de la route";
    }
}