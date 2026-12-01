package fr.utt.lo02.schotten.persistence;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lecteur et écrivain du sous-ensemble JSON utilisé par les sauvegardes.
 */
public final class Json {

    private Json() {
    }

    public static String ecrire(Object valeur) {
        StringBuilder texte = new StringBuilder();
        ecrire(valeur, texte);
        return texte.toString();
    }

    public static Object lire(String texte) {
        Lecteur lecteur = new Lecteur(texte);
        Object valeur = lecteur.lireValeur();
        lecteur.sauter();
        if (!lecteur.fini()) {
            throw new IllegalArgumentException("Contenu inattendu après le JSON");
        }
        return valeur;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> objet(Object valeur) {
        if (!(valeur instanceof Map<?, ?> carte)) {
            throw new IllegalArgumentException("Objet JSON attendu");
        }
        return (Map<String, Object>) carte;
    }

    @SuppressWarnings("unchecked")
    public static List<Object> liste(Object valeur) {
        if (!(valeur instanceof List<?> liste)) {
            throw new IllegalArgumentException("Tableau JSON attendu");
        }
        return (List<Object>) liste;
    }

    public static String chaine(Object valeur) {
        if (!(valeur instanceof String texte)) {
            throw new IllegalArgumentException("Chaîne JSON attendue");
        }
        return texte;
    }

    public static int entier(Object valeur) {
        if (!(valeur instanceof Number nombre)) {
            throw new IllegalArgumentException("Nombre JSON attendu");
        }
        return nombre.intValue();
    }

    public static boolean bool(Object valeur) {
        if (!(valeur instanceof Boolean booleen)) {
            throw new IllegalArgumentException("Booléen JSON attendu");
        }
        return booleen;
    }

    private static void ecrire(Object valeur, StringBuilder texte) {
        if (valeur == null) {
            texte.append("null");
        } else if (valeur instanceof String chaine) {
            texte.append('"').append(echapper(chaine)).append('"');
        } else if (valeur instanceof Boolean || valeur instanceof Integer || valeur instanceof Long) {
            texte.append(valeur);
        } else if (valeur instanceof Map<?, ?> objet) {
            texte.append('{');
            boolean premier = true;
            for (Map.Entry<?, ?> entree : objet.entrySet()) {
                if (!premier) {
                    texte.append(',');
                }
                premier = false;
                texte.append('"').append(echapper(String.valueOf(entree.getKey()))).append("\":");
                ecrire(entree.getValue(), texte);
            }
            texte.append('}');
        } else if (valeur instanceof List<?> liste) {
            texte.append('[');
            boolean premier = true;
            for (Object element : liste) {
                if (!premier) {
                    texte.append(',');
                }
                premier = false;
                ecrire(element, texte);
            }
            texte.append(']');
        } else {
            throw new IllegalArgumentException("Valeur non sérialisable : " + valeur.getClass().getSimpleName());
        }
    }

    private static String echapper(String texte) {
        StringBuilder sortie = new StringBuilder();
        for (int i = 0; i < texte.length(); i++) {
            char caractere = texte.charAt(i);
            switch (caractere) {
                case '"' -> sortie.append("\\\"");
                case '\\' -> sortie.append("\\\\");
                case '\n' -> sortie.append("\\n");
                case '\r' -> sortie.append("\\r");
                case '\t' -> sortie.append("\\t");
                default -> sortie.append(caractere);
            }
        }
        return sortie.toString();
    }

    private static final class Lecteur {
        private final String texte;
        private int index;

        private Lecteur(String texte) {
            this.texte = texte;
        }

        private boolean fini() {
            return index >= texte.length();
        }

        private Object lireValeur() {
            sauter();
            if (fini()) {
                throw new IllegalArgumentException("JSON vide");
            }
            char caractere = texte.charAt(index);
            return switch (caractere) {
                case '{' -> lireObjet();
                case '[' -> lireTableau();
                case '"' -> lireChaine();
                case 't', 'f' -> lireBooleen();
                case 'n' -> lireNul();
                default -> lireNombre();
            };
        }

        private Map<String, Object> lireObjet() {
            avancer('{');
            Map<String, Object> objet = new LinkedHashMap<>();
            sauter();
            if (regarder('}')) {
                index++;
                return objet;
            }
            while (true) {
                sauter();
                String cle = lireChaine();
                sauter();
                avancer(':');
                objet.put(cle, lireValeur());
                sauter();
                if (regarder('}')) {
                    index++;
                    return objet;
                }
                avancer(',');
            }
        }

        private List<Object> lireTableau() {
            avancer('[');
            List<Object> liste = new ArrayList<>();
            sauter();
            if (regarder(']')) {
                index++;
                return liste;
            }
            while (true) {
                liste.add(lireValeur());
                sauter();
                if (regarder(']')) {
                    index++;
                    return liste;
                }
                avancer(',');
            }
        }

        private String lireChaine() {
            avancer('"');
            StringBuilder valeur = new StringBuilder();
            while (!fini()) {
                char caractere = texte.charAt(index++);
                if (caractere == '"') {
                    return valeur.toString();
                }
                if (caractere == '\\') {
                    if (fini()) {
                        throw new IllegalArgumentException("Échappement incomplet");
                    }
                    char suivant = texte.charAt(index++);
                    valeur.append(switch (suivant) {
                        case '"', '\\', '/' -> suivant;
                        case 'n' -> '\n';
                        case 'r' -> '\r';
                        case 't' -> '\t';
                        default -> throw new IllegalArgumentException("Échappement inconnu");
                    });
                } else {
                    valeur.append(caractere);
                }
            }
            throw new IllegalArgumentException("Chaîne non terminée");
        }

        private Boolean lireBooleen() {
            if (texte.startsWith("true", index)) {
                index += 4;
                return true;
            }
            if (texte.startsWith("false", index)) {
                index += 5;
                return false;
            }
            throw new IllegalArgumentException("Booléen invalide");
        }

        private Object lireNul() {
            if (texte.startsWith("null", index)) {
                index += 4;
                return null;
            }
            throw new IllegalArgumentException("Valeur nulle invalide");
        }

        private Number lireNombre() {
            int debut = index;
            if (regarder('-')) {
                index++;
            }
            if (fini() || !Character.isDigit(texte.charAt(index))) {
                throw new IllegalArgumentException("Nombre invalide");
            }
            while (!fini() && Character.isDigit(texte.charAt(index))) {
                index++;
            }
            String nombre = texte.substring(debut, index);
            try {
                return Integer.valueOf(nombre);
            } catch (NumberFormatException exception) {
                return Long.valueOf(nombre);
            }
        }

        private void sauter() {
            while (!fini() && Character.isWhitespace(texte.charAt(index))) {
                index++;
            }
        }

        private void avancer(char attendu) {
            sauter();
            if (fini() || texte.charAt(index) != attendu) {
                throw new IllegalArgumentException("Caractère attendu : " + attendu);
            }
            index++;
        }

        private boolean regarder(char caractere) {
            return !fini() && texte.charAt(index) == caractere;
        }
    }
}
