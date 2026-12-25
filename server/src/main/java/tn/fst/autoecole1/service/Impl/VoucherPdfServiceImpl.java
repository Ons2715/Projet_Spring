package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Enum.StatutReservation;
import tn.fst.autoecole1.Entity.Reservation;
import tn.fst.autoecole1.Entity.Utilisateur;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

/**
 * Voucher PDF d'une réservation, charte « anthracite + rouge ».
 * Le contenu du QR code est inchangé (compatibilité avec les vouchers déjà téléchargés) :
 * "EduCar validation=<code>;reservation=<id>". Le moniteur le scanne ou tape le code à 6 chiffres.
 */
@Service
public class VoucherPdfServiceImpl implements VoucherPdfService {

    static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH);
    static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    // Charte
    static final Color ANTHRACITE = new Color(31, 35, 41);
    static final Color ANTHRACITE_LIGHT = new Color(58, 64, 73);
    static final Color ROUGE = new Color(220, 38, 38);
    static final Color ROUGE_SOFT = new Color(254, 242, 242);
    static final Color GRIS_FOND = new Color(246, 246, 247);
    static final Color GRIS_BORD = new Color(226, 228, 232);
    static final Color GRIS_TEXTE = new Color(91, 100, 112);
    static final Color VERT = new Color(31, 138, 91);

    static final Font F_BRAND = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 26, Color.WHITE);
    static final Font F_BRAND_RED = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 26, ROUGE);
    static final Font F_HEADER_SUB = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(200, 204, 210));
    static final Font F_HEADER_REF = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.WHITE);
    static final Font F_SECTION = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, ROUGE);
    static final Font F_LABEL = FontFactory.getFont(FontFactory.HELVETICA, 9, GRIS_TEXTE);
    static final Font F_VALUE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, ANTHRACITE);
    static final Font F_BIG_DATE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 17, ANTHRACITE);
    static final Font F_BIG_TIME = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 30, ROUGE);
    static final Font F_CODE = FontFactory.getFont(FontFactory.COURIER_BOLD, 24, ANTHRACITE);
    static final Font F_SMALL = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, GRIS_TEXTE);
    static final Font F_SMALL_BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, ANTHRACITE);

    private static final Map<StatutReservation, String> STATUTS = Map.of(
            StatutReservation.reservee, "CONFIRMÉE",
            StatutReservation.terminee, "EFFECTUÉE",
            StatutReservation.annulee, "ANNULÉE",
            StatutReservation.ANNULEE_PAR_MONITEUR, "ANNULÉE (MONITEUR)",
            StatutReservation.ANNULEE_PAR_CANDIDAT, "ANNULÉE",
            StatutReservation.ABSENT, "ABSENCE");

    /**
     * Assemble la page A4 et renvoie le contenu du PDF. Un filigrane est ajouté si la séance est annulée ou
     * marquée absente.
     */
    @Override
    public byte[] generate(Reservation reservation) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 40, 40, 36, 36);
            PdfWriter writer = PdfWriter.getInstance(document, output);
            document.addTitle("Voucher EduCar " + voucherId(reservation.getId()));
            document.addCreator("EduCar");
            document.open();

            document.add(header(reservation));
            document.add(laneStripe());
            document.add(body(reservation));
            document.add(footer(reservation));

            if (reservation.getStatut() != null && reservation.getStatut() != StatutReservation.reservee
                    && reservation.getStatut() != StatutReservation.terminee) {
                watermark(writer, STATUTS.getOrDefault(reservation.getStatut(), "ANNULÉE"));
            }
            document.close();
            return output.toByteArray();
        } catch (Exception exception) {
            throw new IllegalStateException("Impossible de generer le voucher PDF.", exception);
        }
    }

    /** Référence du voucher, par exemple EDUCAR-00000012. */
    public static String voucherId(Integer reservationId) {
        return "EDUCAR-" + String.format("%08d", reservationId);
    }

    /** Contenu du QR code (format historique, lu par le scanner du moniteur). */
    public static String qrContent(Reservation reservation) {
        String code = reservation.getCodeValidation();
        return "EduCar validation="
                + (code == null || code.isBlank() ? voucherId(reservation.getId()) : code)
                + ";reservation=" + reservation.getId();
    }

    // ------------------------------------------------------------------ Blocs

    /** En-tête : logo, référence du voucher et statut de la réservation. */
    private PdfPTable header(Reservation reservation) {
        PdfPTable table = new PdfPTable(new float[]{3f, 2f});
        table.setWidthPercentage(100);

        Paragraph brand = new Paragraph();
        brand.add(new Chunk("Edu", F_BRAND));
        brand.add(new Chunk("Car", F_BRAND_RED));
        PdfPCell left = cell(ANTHRACITE, 18, 22);
        left.addElement(brand);
        Paragraph sub = new Paragraph("VOUCHER DE SÉANCE DE CONDUITE", F_HEADER_SUB);
        sub.setSpacingBefore(2);
        left.addElement(sub);
        table.addCell(left);

        PdfPCell right = cell(ANTHRACITE, 18, 22);
        right.setVerticalAlignment(Element.ALIGN_MIDDLE);
        Paragraph ref = new Paragraph(voucherId(reservation.getId()), F_HEADER_REF);
        ref.setAlignment(Element.ALIGN_RIGHT);
        right.addElement(ref);
        Paragraph statut = new Paragraph();
        statut.setAlignment(Element.ALIGN_RIGHT);
        statut.setSpacingBefore(6);
        StatutReservation s = reservation.getStatut() == null ? StatutReservation.reservee : reservation.getStatut();
        Font chipFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9,
                s == StatutReservation.reservee || s == StatutReservation.terminee ? new Color(134, 239, 172) : new Color(252, 165, 165));
        statut.add(new Chunk(STATUTS.getOrDefault(s, s.name()), chipFont));
        right.addElement(statut);
        table.addCell(right);
        return table;
    }

    /** Bande « marquage au sol » rouge / blanc. */
    static PdfPTable laneStripe() {
        int segments = 24;
        PdfPTable stripe = new PdfPTable(segments);
        stripe.setWidthPercentage(100);
        for (int i = 0; i < segments; i++) {
            PdfPCell c = new PdfPCell();
            c.setFixedHeight(5);
            c.setBorder(Rectangle.NO_BORDER);
            c.setBackgroundColor(i % 2 == 0 ? ROUGE : Color.WHITE);
            stripe.addCell(c);
        }
        stripe.setSpacingAfter(18);
        return stripe;
    }

    /** Corps : à gauche la séance, le candidat et le moniteur ; à droite le QR code et le code à 6 chiffres. */
    private PdfPTable body(Reservation reservation) throws Exception {
        PdfPTable layout = new PdfPTable(new float[]{1.65f, 1f});
        layout.setWidthPercentage(100);

        // Colonne gauche : séance + candidat + moniteur
        PdfPCell left = new PdfPCell();
        left.setBorder(Rectangle.NO_BORDER);
        left.setPaddingRight(14);

        PdfPTable seance = card();
        PdfPCell s = cardCell();
        s.addElement(section("VOTRE SÉANCE"));
        Paragraph date = new Paragraph(capitalize(reservation.getDateReservation().format(DATE_FORMAT)), F_BIG_DATE);
        date.setSpacingBefore(4);
        s.addElement(date);
        Paragraph heure = new Paragraph(reservation.getDateReservation().format(TIME_FORMAT), F_BIG_TIME);
        s.addElement(heure);
        s.addElement(keyValues(
                "Durée", duree(reservation.getDureeMinutes()),
                "Prix", prix(reservation.getPrixSeance())));
        s.addElement(keyValue("Lieu de rencontre", safe(reservation.getAdresseDepart())));
        seance.addCell(s);
        left.addElement(seance);

        PdfPTable personnes = new PdfPTable(2);
        personnes.setWidthPercentage(100);
        personnes.setSpacingBefore(12);
        PdfPCell candidat = cardCell();
        candidat.addElement(section("CANDIDAT"));
        candidat.addElement(keyValue("Nom", studentName(reservation)));
        candidat.addElement(keyValue("Téléphone", studentPhone(reservation)));
        candidat.addElement(keyValue("Email", studentEmail(reservation)));
        PdfPCell moniteur = cardCell();
        moniteur.addElement(section("MONITEUR"));
        moniteur.addElement(keyValue("Nom", monitorName(reservation)));
        moniteur.addElement(keyValue("Téléphone", monitorPhone(reservation)));
        moniteur.addElement(keyValue("Formation", studentFormation(reservation)));
        personnes.addCell(withGap(candidat, true));
        personnes.addCell(withGap(moniteur, false));
        left.addElement(personnes);
        layout.addCell(left);

        // Colonne droite : QR code + code à saisir
        PdfPCell right = new PdfPCell();
        right.setBorder(Rectangle.BOX);
        right.setBorderColor(GRIS_BORD);
        right.setBorderWidth(1f);
        right.setBackgroundColor(GRIS_FOND);
        right.setPadding(16);

        Paragraph qrTitle = section("CONTRÔLE PAR LE MONITEUR");
        qrTitle.setAlignment(Element.ALIGN_CENTER);
        right.addElement(qrTitle);

        Image qr = Image.getInstance(qrPng(qrContent(reservation)));
        qr.scaleToFit(150, 150);
        qr.setAlignment(Element.ALIGN_CENTER);
        qr.setSpacingBefore(6);
        right.addElement(qr);

        Paragraph codeLabel = new Paragraph("Code de validation", F_LABEL);
        codeLabel.setAlignment(Element.ALIGN_CENTER);
        codeLabel.setSpacingBefore(6);
        right.addElement(codeLabel);

        PdfPTable codeBox = new PdfPTable(1);
        codeBox.setWidthPercentage(92);
        PdfPCell codeCell = new PdfPCell(new Phrase(formatCode(reservation.getCodeValidation()), F_CODE));
        codeCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        codeCell.setBackgroundColor(Color.WHITE);
        codeCell.setBorderColor(ROUGE);
        codeCell.setBorderWidth(1.5f);
        codeCell.setPaddingTop(8);
        codeCell.setPaddingBottom(11);
        codeBox.addCell(codeCell);
        codeBox.setSpacingBefore(4);
        right.addElement(codeBox);

        Paragraph hint = new Paragraph(
                "Le moniteur scanne ce QR code depuis son espace, ou saisit le code ci-dessus.", F_SMALL);
        hint.setAlignment(Element.ALIGN_CENTER);
        hint.setSpacingBefore(10);
        right.addElement(hint);
        layout.addCell(right);
        return layout;
    }

    /** Pied de page : conseils avant la séance et référence. */
    private PdfPTable footer(Reservation reservation) {
        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(100);
        table.setSpacingBefore(18);
        PdfPCell c = cell(ROUGE_SOFT, 12, 14);
        c.setBorder(Rectangle.LEFT);
        c.setBorderColorLeft(ROUGE);
        c.setBorderWidthLeft(3f);
        Paragraph title = new Paragraph("À savoir avant votre séance", F_SMALL_BOLD);
        c.addElement(title);
        c.addElement(bullet("Présentez-vous 5 minutes avant l'heure prévue au lieu de rencontre indiqué."));
        c.addElement(bullet("Gardez ce voucher sur votre téléphone ou imprimé : le moniteur le validera au début de la séance."));
        c.addElement(bullet("Annulation depuis votre espace : remboursement selon le délai restant (montant affiché avant confirmation). "
                + "Une absence non annulée n'est pas remboursée."));
        c.addElement(bullet("Ne communiquez votre code de validation qu'à votre moniteur."));
        table.addCell(c);

        PdfPTable meta = new PdfPTable(2);
        meta.setWidthPercentage(100);
        meta.setSpacingBefore(10);
        PdfPCell l = new PdfPCell(new Phrase("EduCar - Auto-école", F_SMALL));
        l.setBorder(Rectangle.NO_BORDER);
        PdfPCell r = new PdfPCell(new Phrase("Réf. " + voucherId(reservation.getId()), F_SMALL));
        r.setBorder(Rectangle.NO_BORDER);
        r.setHorizontalAlignment(Element.ALIGN_RIGHT);
        meta.addCell(l);
        meta.addCell(r);

        PdfPTable wrapper = new PdfPTable(1);
        wrapper.setWidthPercentage(100);
        PdfPCell w1 = new PdfPCell(table);
        w1.setBorder(Rectangle.NO_BORDER);
        PdfPCell w2 = new PdfPCell(meta);
        w2.setBorder(Rectangle.NO_BORDER);
        wrapper.addCell(w1);
        wrapper.addCell(w2);
        wrapper.setSpacingBefore(16);
        return wrapper;
    }

    /** Écrit un grand texte transparent en diagonale au milieu de la page. */
    static void watermark(PdfWriter writer, String text) {
        PdfContentByte canvas = writer.getDirectContentUnder();
        PdfGState state = new PdfGState();
        state.setFillOpacity(0.12f);
        canvas.saveState();
        canvas.setGState(state);
        ColumnText.showTextAligned(canvas, Element.ALIGN_CENTER,
                new Phrase(text, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 70, ROUGE)),
                PageSize.A4.getWidth() / 2, PageSize.A4.getHeight() / 2, 35);
        canvas.restoreState();
    }

    // ------------------------------------------------------------------ Outils de mise en page

    /** Cellule colorée sans bordure, avec ses marges verticale et horizontale. */
    static PdfPCell cell(Color background, float paddingV, float paddingH) {
        PdfPCell c = new PdfPCell();
        c.setBorder(Rectangle.NO_BORDER);
        c.setBackgroundColor(background);
        c.setPaddingTop(paddingV);
        c.setPaddingBottom(paddingV + 4);
        c.setPaddingLeft(paddingH);
        c.setPaddingRight(paddingH);
        return c;
    }

    /** Tableau d'une colonne qui sert de cadre à une carte. */
    static PdfPTable card() {
        PdfPTable t = new PdfPTable(1);
        t.setWidthPercentage(100);
        return t;
    }

    /** Cellule blanche à bordure grise : le contenu d'une carte. */
    static PdfPCell cardCell() {
        PdfPCell c = new PdfPCell();
        c.setBorder(Rectangle.BOX);
        c.setBorderColor(GRIS_BORD);
        c.setBorderWidth(1f);
        c.setPadding(14);
        c.setPaddingTop(10);
        c.setBackgroundColor(Color.WHITE);
        return c;
    }

    /** Petite marge entre deux cartes côte à côte. */
    static PdfPCell withGap(PdfPCell inner, boolean left) {
        PdfPTable t = new PdfPTable(1);
        t.setWidthPercentage(100);
        t.addCell(inner);
        PdfPCell outer = new PdfPCell(t);
        outer.setBorder(Rectangle.NO_BORDER);
        outer.setPaddingRight(left ? 6 : 0);
        outer.setPaddingLeft(left ? 0 : 6);
        return outer;
    }

    /** Titre de section en rouge. */
    static Paragraph section(String title) {
        Paragraph p = new Paragraph(title, F_SECTION);
        p.setSpacingAfter(2);
        return p;
    }

    /** Libellé gris avec sa valeur en gras en dessous. */
    static Paragraph keyValue(String label, String value) {
        Paragraph p = new Paragraph();
        p.setSpacingBefore(6);
        p.add(new Chunk(label + "\n", F_LABEL));
        p.add(new Chunk(value, F_VALUE));
        return p;
    }

    /** Deux couples libellé / valeur côte à côte. */
    private static PdfPTable keyValues(String l1, String v1, String l2, String v2) {
        PdfPTable t = new PdfPTable(2);
        t.setWidthPercentage(100);
        for (String[] kv : new String[][]{{l1, v1}, {l2, v2}}) {
            PdfPCell c = new PdfPCell();
            c.setBorder(Rectangle.NO_BORDER);
            c.setPadding(0);
            c.addElement(keyValue(kv[0], kv[1]));
            t.addCell(c);
        }
        return t;
    }

    /** Ligne de liste précédée d'un tiret rouge. */
    static Paragraph bullet(String text) {
        Paragraph p = new Paragraph();
        p.setSpacingBefore(3);
        p.add(new Chunk("–  ", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, ROUGE)));
        p.add(new Chunk(text, F_SMALL));
        return p;
    }

    /** Génère l'image PNG du QR code qui contient ce texte. */
    static byte[] qrPng(String content) throws Exception {
        BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 320, 320,
                Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M, EncodeHintType.MARGIN, 1));
        ByteArrayOutputStream qrOutput = new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(matrix, "PNG", qrOutput);
        return qrOutput.toByteArray();
    }

    /** Affiche le code en deux groupes de 3 chiffres ("123 456"), ou des tirets s'il est absent. */
    private static String formatCode(String code) {
        if (code == null || code.length() != 6) {
            return code == null ? "------" : code;
        }
        return code.substring(0, 3) + " " + code.substring(3);
    }

    /** Affiche la durée en heures si elle est ronde, sinon en minutes. */
    private static String duree(int minutes) {
        return minutes % 60 == 0 ? (minutes / 60) + " h" : minutes + " min";
    }

    /** Affiche le prix en DT, ou « Inclus dans la formation » s'il est absent. */
    private static String prix(BigDecimal prix) {
        return prix == null ? "Inclus dans la formation" : prix.setScale(2) + " DT";
    }

    /** Met la première lettre en majuscule. */
    static String capitalize(String s) {
        return s == null || s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Nom du candidat, ou « Candidat » s'il est inconnu. */
    private String studentName(Reservation reservation) {
        Utilisateur user = reservation.getEleve() == null ? null : reservation.getEleve().getUtilisateur();
        return user == null ? "Candidat" : safe(user.getNom());
    }

    /** Nom du moniteur, ou « Non attribué ». */
    private String monitorName(Reservation reservation) {
        Utilisateur user = reservation.getMoniteur() == null ? null : reservation.getMoniteur().getUtilisateur();
        return user == null ? "Non attribué" : safe(user.getNom());
    }

    /** Téléphone du candidat, ou « Non renseigné ». */
    private String studentPhone(Reservation reservation) {
        Utilisateur user = reservation.getEleve() == null ? null : reservation.getEleve().getUtilisateur();
        return user == null ? "Non renseigné" : safe(user.getTelephone());
    }

    /** Email du candidat, ou « Non renseigné ». */
    private String studentEmail(Reservation reservation) {
        Utilisateur user = reservation.getEleve() == null ? null : reservation.getEleve().getUtilisateur();
        return user == null ? "Non renseigné" : safe(user.getEmail());
    }

    /** Formation du candidat, ou « Non renseignée ». */
    private String studentFormation(Reservation reservation) {
        return reservation.getEleve() == null || reservation.getEleve().getFormation() == null
                ? "Non renseignée" : safe(reservation.getEleve().getFormation().getNom());
    }

    /** Téléphone du moniteur, ou « Non renseigné ». */
    private String monitorPhone(Reservation reservation) {
        Utilisateur user = reservation.getMoniteur() == null ? null : reservation.getMoniteur().getUtilisateur();
        return user == null ? "Non renseigné" : safe(user.getTelephone());
    }

    /** Remplace une valeur vide par « Non renseigné ». */
    static String safe(String value) {
        return value == null || value.isBlank() ? "Non renseigné" : value;
    }
}