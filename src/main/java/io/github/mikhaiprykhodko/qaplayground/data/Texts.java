package io.github.mikhaiprykhodko.qaplayground.data;

import java.util.Map;

/** Expected UI texts per language — only the strings the tests assert on. Same data as the TS repo. */
public record Texts(
        Nav nav,
        String cookieAccept,
        Login login,
        String searchPlaceholder,
        Map<Market, String> marketName,
        Forms forms,
        Shop shop,
        Cart cart,
        String checkoutSuccess) {

    public record Nav(String home, String forms, String tables, String shop, String main) {}

    public record Login(
            String invalid, String locked, String required, String username, String password, String submit) {}

    /** {@code postalError} is a template with one {@code %s} for the market name. */
    public record Forms(String success, String required, String postalErrorTemplate) {
        public String postalError(String marketName) {
            return postalErrorTemplate.formatted(marketName);
        }
    }

    public record Shop(String addToCart, String outOfStock) {}

    public record Cart(String title, String empty, String free) {}

    public static Texts of(Lang lang) {
        return TEXTS.get(lang);
    }

    private static final Map<Lang, Texts> TEXTS = Map.of(
            Lang.EN,
            new Texts(
                    new Nav("Home", "Forms", "Tables", "Shop", "Main"),
                    "Accept all",
                    new Login(
                            "Invalid username or password",
                            "This user has been locked out",
                            "Username and password are required",
                            "Username",
                            "Password",
                            "Log in"),
                    "Search products…",
                    Map.of(
                            Market.CH,
                            "Switzerland",
                            Market.DE,
                            "Germany",
                            Market.AT,
                            "Austria",
                            Market.UK,
                            "United Kingdom"),
                    new Forms("Registration successful!", "This field is required", "Invalid postal code for %s"),
                    new Shop("Add to cart", "Out of stock"),
                    new Cart("Shopping cart", "Your cart is empty", "Free"),
                    "Thank you for your order!"),
            Lang.DE,
            new Texts(
                    new Nav("Start", "Formulare", "Tabellen", "Shop", "Hauptnavigation"),
                    "Alle akzeptieren",
                    new Login(
                            "Ungültiger Benutzername oder Passwort",
                            "Dieser Benutzer wurde gesperrt",
                            "Benutzername und Passwort sind erforderlich",
                            "Benutzername",
                            "Passwort",
                            "Anmelden"),
                    "Produkte suchen…",
                    Map.of(
                            Market.CH,
                            "Schweiz",
                            Market.DE,
                            "Deutschland",
                            Market.AT,
                            "Österreich",
                            Market.UK,
                            "Vereinigtes Königreich"),
                    new Forms(
                            "Registrierung erfolgreich!",
                            "Dieses Feld ist erforderlich",
                            "Ungültige Postleitzahl für %s"),
                    new Shop("In den Warenkorb", "Ausverkauft"),
                    new Cart("Warenkorb", "Ihr Warenkorb ist leer", "Kostenlos"),
                    "Vielen Dank für Ihre Bestellung!"),
            Lang.FR,
            new Texts(
                    new Nav("Accueil", "Formulaires", "Tableaux", "Boutique", "Navigation principale"),
                    "Tout accepter",
                    new Login(
                            "Nom d'utilisateur ou mot de passe invalide",
                            "Cet utilisateur a été bloqué",
                            "Le nom d'utilisateur et le mot de passe sont obligatoires",
                            "Nom d'utilisateur",
                            "Mot de passe",
                            "Se connecter"),
                    "Rechercher des produits…",
                    Map.of(
                            Market.CH,
                            "Suisse",
                            Market.DE,
                            "Allemagne",
                            Market.AT,
                            "Autriche",
                            Market.UK,
                            "Royaume-Uni"),
                    new Forms("Inscription réussie !", "Ce champ est obligatoire", "Code postal invalide pour %s"),
                    new Shop("Ajouter au panier", "En rupture de stock"),
                    new Cart("Panier", "Votre panier est vide", "Gratuite"),
                    "Merci pour votre commande !"),
            Lang.IT,
            new Texts(
                    new Nav("Home", "Moduli", "Tabelle", "Negozio", "Navigazione principale"),
                    "Accetta tutti",
                    new Login(
                            "Nome utente o password non validi",
                            "Questo utente è stato bloccato",
                            "Nome utente e password sono obbligatori",
                            "Nome utente",
                            "Password",
                            "Accedi"),
                    "Cerca prodotti…",
                    Map.of(
                            Market.CH,
                            "Svizzera",
                            Market.DE,
                            "Germania",
                            Market.AT,
                            "Austria",
                            Market.UK,
                            "Regno Unito"),
                    new Forms("Registrazione completata!", "Questo campo è obbligatorio", "NPA non valido per %s"),
                    new Shop("Aggiungi al carrello", "Esaurito"),
                    new Cart("Carrello", "Il tuo carrello è vuoto", "Gratuita"),
                    "Grazie per il tuo ordine!"));
}
