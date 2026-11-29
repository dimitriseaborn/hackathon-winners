package com.example.brillo.brioAPI;

import com.example.brillo.brioAPI.dto.EchelleCote;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EchelleCoteConverterTest {
    private final EchelleCote echelle = new EchelleCote(0, 1, 1, -1, -1, List.of(
            new EchelleCote.Element("bareme-1", "GLO-2100", "LETTRE", List.of(
                    new EchelleCote.Cote("A_PLUS", new EchelleCote.ValeurNote(90),
                            new EchelleCote.ValeurNote(100)),
                    new EchelleCote.Cote("B", new EchelleCote.ValeurNote(80),
                            new EchelleCote.ValeurNote(89.99)),
                    new EchelleCote.Cote("E", new EchelleCote.ValeurNote(0),
                            new EchelleCote.ValeurNote(59.99))
            )),
            new EchelleCote.Element("bareme-2", "GLO-2004", "LETTRE", List.of(
                    new EchelleCote.Cote("A", new EchelleCote.ValeurNote(85),
                            new EchelleCote.ValeurNote(100)),
                    new EchelleCote.Cote("B", new EchelleCote.ValeurNote(75),
                            new EchelleCote.ValeurNote(84.99))
            ))
    ));

    @Test
    void convertsPercentageUsingThisCourseGradeRanges() {
        assertEquals("A+", EchelleCoteConverter.cotePourcentage(echelle, "GLO-2100", 95));
        assertEquals("B", EchelleCoteConverter.cotePourcentage(echelle, "GLO-2100", 85));
        assertEquals("A", EchelleCoteConverter.cotePourcentage(echelle, "GLO-2004", 85));
        assertEquals("E", EchelleCoteConverter.cotePourcentage(echelle, "GLO-2100", 0));
    }

    @Test
    void convertsLetterToTheMinimumPercentageForThatCourse() {
        assertEquals(90.0, EchelleCoteConverter.pourcentageMinimalPourCote(echelle, "GLO-2100", "a+"));
        assertEquals(90.0, EchelleCoteConverter.pourcentageMinimalPourCote(echelle, "GLO-2100", "A_PLUS"));
        assertEquals(80.0, EchelleCoteConverter.pourcentageMinimalPourCote(echelle, "GLO-2100", "B"));
    }

    @Test
    void returnsNoConversionWhenTheScaleHasNoMatchingGrade() {
        assertNull(EchelleCoteConverter.cotePourcentage(echelle, "GLO-2100", 75));
        assertNull(EchelleCoteConverter.pourcentageMinimalPourCote(echelle, "GLO-2100", "C"));
        assertNull(EchelleCoteConverter.cotePourcentage(null, "GLO-2100", 95));
    }
}