package com.fiscalis.ui.screens;

import com.fiscalis.ui.components.Brand;
import com.fiscalis.ui.components.GridBackground;
import com.fiscalis.ui.components.Icons;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Privacy Policy, Help (FAQs) and Contact Us. Reached from the footer of the role page. */
public class InfoScreen extends StackPane {

    public enum Kind { PRIVACY, HELP, CONTACT }

    public InfoScreen(Kind kind, Runnable onBack) {
        getStyleClass().add("page-bg");

        Button back = new Button("Back");
        back.getStyleClass().add("back-link");
        back.setGraphic(Icons.of("fas-arrow-left", 14));
        back.setOnAction(e -> onBack.run());

        Label title = new Label(titleOf(kind));
        title.getStyleClass().add("mega-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox head = new HBox(back, spacer, Brand.wordmark(30));
        head.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(16);
        card.getStyleClass().add("info-card");
        card.setMaxWidth(Double.MAX_VALUE);
        switch (kind) {
            case PRIVACY:
                privacy(card);
                break;
            case HELP:
                help(card);
                break;
            default:
                contact(card);
                break;
        }
        VBox holder = new VBox(card);
        holder.setPadding(new Insets(0, 10, 30, 0));
        ScrollPane scroll = new ScrollPane(holder);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        VBox content = new VBox(10, head, title, scroll);
        content.setMaxSize(1240, 960);
        content.setPadding(new Insets(28, 64, 24, 64));
        getChildren().addAll(new GridBackground(), content);
    }

    private static String titleOf(Kind kind) {
        switch (kind) {
            case PRIVACY: return "Privacy Policy";
            case HELP: return "Help & FAQs";
            default: return "Contact Us";
        }
    }

    // ---------------------------------------------------------------- privacy

    private static void privacy(VBox card) {
        card.getChildren().add(text("Last updated: November 2026. Fiscalis is a university project (Software Design "
                + "and Analysis, FAST-NUCES Islamabad). It imitates a tax portal for learning and is not connected to "
                + "the FBR or to any bank.", "body-copy"));
        section(card, "1. What we keep",
                "Your name, CNIC, e-mail, NTN, address and mobile number, plus the income, withholding tax, assets, "
                + "liabilities and expenses you type into your returns.");
        section(card, "2. Why we keep it",
                "Only to calculate your tax, build Forms 114 and 116, issue payment slips and receipts, and let FBR "
                + "officers review submitted returns inside this app.");
        section(card, "3. Who can see it",
                "You can see your own data. A tax consultant can see only the clients who linked them. An FBR officer "
                + "can open submitted returns for audit but cannot change your figures. Nobody else can see it.");
        section(card, "4. Passwords",
                "Passwords are never stored as plain text. Only a salted BCrypt hash is saved, and five wrong attempts "
                + "lock the account for 15 minutes. A session ends after 15 minutes of inactivity.");
        section(card, "5. Sharing",
                "We do not sell or share your data. It stays in the project's own database. NTN registration and "
                + "payments are simulated, so nothing is sent to FBR or a real bank.");
        section(card, "6. Keeping and removing data",
                "Data stays until the demo database is reset. To have an account removed earlier, write to us using "
                + "the Contact Us page.");
        section(card, "7. Changes",
                "If this policy changes, the date at the top changes too.");
    }

    // ---------------------------------------------------------------- help

    private static void help(VBox card) {
        faq(card, "What is Fiscalis?",
                "A desktop tax and wealth management system. You register an NTN, file Form 114 (income), prepare "
                + "Form 116 (wealth statement), submit, get a PSID payment slip and pay to receive a CPR receipt.");
        faq(card, "How do I create an account?",
                "Pick Taxpayer or Tax Consultant on the previous page, then choose Create account. You need a CNIC "
                + "(13 digits), your name, an e-mail and a password of at least 8 characters with a letter and a digit.");
        faq(card, "Do I need an NTN to sign up?",
                "No. Sign up with your CNIC first. When you are ready, open the profile menu (top right) and choose "
                + "Register NTN. Form 114 and Form 116 need an NTN.");
        faq(card, "What is the difference between Form 114 and Form 116?",
                "Form 114 is your income tax return: income, withholding tax and the tax due. Form 116 is your wealth "
                + "statement: assets, liabilities and expenses, which must agree with the income you declared.");
        faq(card, "Why does my wealth statement not balance?",
                "The reconciler compares the change in your net wealth with your declared income minus expenses. "
                + "A gap means an expense, a loan, an asset value or an income figure is missing or wrong. The widget "
                + "shows the gap and a hint. Assets are entered at what you paid (historical cost).");
        faq(card, "What is the ATL?",
                "The Active Taxpayer List. You start as a Non-Filer and become a Filer once your return is submitted. "
                + "Non-Filers pay a higher surcharge.");
        faq(card, "What is a PSID and a CPR?",
                "A PSID is a 17-digit payment slip number for a submitted return. After you pay it, you get a CPR "
                + "(Computerized Payment Receipt) as proof of payment.");
        faq(card, "Is the payment real?",
                "No. Payments go to a simulated bank. No real money moves.");
        faq(card, "Can I change a return after submitting it?",
                "No. A submitted return and its wealth statement are locked and open read-only.");
        faq(card, "My account is locked.",
                "Five wrong passwords lock an account for 15 minutes. Wait and try again.");
    }

    private static void faq(VBox card, String q, String a) {
        Label ql = new Label(q);
        ql.getStyleClass().add("faq-q");
        Label al = new Label(a);
        al.getStyleClass().add("faq-a");
        VBox item = new VBox(ql, al);
        item.getStyleClass().add("faq-item");
        card.getChildren().add(item);
    }

    // ---------------------------------------------------------------- contact

    private static void contact(VBox card) {
        section(card, "Project team", "Farhan Waseem and Sarim Abbas");
        section(card, "Questions and feedback", "Open an issue on GitHub at farhanGPT/Fiscalis. Use sample data and leave personal identifiers out of screenshots.");
    }

    private static void section(VBox card, String heading, String body) {
        Label h = new Label(heading);
        h.getStyleClass().add("info-heading");
        card.getChildren().addAll(h, text(body, "body-copy"));
    }

    private static Label text(String s, String css) {
        Label l = new Label(s);
        l.getStyleClass().add(css);
        l.setWrapText(true);
        return l;
    }
}
