package com.example.brillo.brioAPI;

import com.example.brillo.brioAPI.dto.EchelleCote;

import java.util.Comparator;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Stream;

public final class EchelleCoteConverter {
    private EchelleCoteConverter() {
    }

    public static String cotePourcentage(EchelleCote echelle, String codeCours, double pourcentage) {
        if (!Double.isFinite(pourcentage)) {
            return null;
        }

        return cotes(echelle, codeCours)
                .filter(cote -> cote.cote() != null
                        && cote.noteMinimale() != null
                        && cote.noteMaximale() != null
                        && pourcentage >= cote.noteMinimale().valeur()
                        && pourcentage <= cote.noteMaximale().valeur())
                .max(Comparator.comparingDouble(cote -> cote.noteMinimale().valeur()))
                .map(cote -> afficherCote(cote.cote()))
                .orElse(null);
    }

    public static Double pourcentageMinimalPourCote(EchelleCote echelle, String codeCours,
                                                     String coteCherchee) {
        if (coteCherchee == null || coteCherchee.isBlank()) {
            return null;
        }

        String coteNormalisee = normaliserCote(coteCherchee);
        return cotes(echelle, codeCours)
                .filter(cote -> cote.cote() != null
                        && cote.noteMinimale() != null
                        && normaliserCote(cote.cote()).equals(coteNormalisee))
                .map(cote -> cote.noteMinimale().valeur())
                .findFirst()
                .orElse(null);
    }

    private static Stream<EchelleCote.Cote> cotes(EchelleCote echelle, String codeCours) {
        if (echelle == null || echelle.elements() == null) {
            return Stream.empty();
        }

        return echelle.elements().stream()
                .filter(Objects::nonNull)
                .filter(element -> codeCours == null || codeCours.isBlank()
                        || element.codeCours() != null
                        && codeCours.trim().equalsIgnoreCase(element.codeCours().trim()))
                .filter(element -> element.cotes() != null)
                .flatMap(element -> element.cotes().stream())
                .filter(Objects::nonNull);
    }

    private static String afficherCote(String cote) {
        return cote.trim()
                .replace("_PLUS", "+")
                .replace("_MOINS", "-")
                .replace("_MINUS", "-");
    }

    private static String normaliserCote(String cote) {
        return cote.trim()
                .toUpperCase(Locale.ROOT)
                .replace("_MINUS", "_MOINS")
                .replace("+", "_PLUS")
                .replace("-", "_MOINS")
                .replaceAll("\\s+", "_");
    }
}