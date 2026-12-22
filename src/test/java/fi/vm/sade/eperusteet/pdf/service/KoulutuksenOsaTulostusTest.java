package fi.vm.sade.eperusteet.pdf.service;

import fi.vm.sade.eperusteet.pdf.dto.amosaa.koulutustoimija.OpetussuunnitelmaKaikkiDto;
import fi.vm.sade.eperusteet.pdf.dto.amosaa.teksti.KoulutuksenosanPaikallinenTarkennusDto;
import fi.vm.sade.eperusteet.pdf.dto.amosaa.teksti.SisaltoViiteExportDto;
import fi.vm.sade.eperusteet.pdf.dto.dokumentti.DokumenttiAmosaa;
import fi.vm.sade.eperusteet.pdf.dto.dokumentti.DokumenttiBase;
import fi.vm.sade.eperusteet.pdf.dto.dokumentti.DokumenttiPeruste;
import fi.vm.sade.eperusteet.pdf.dto.enums.Kieli;
import fi.vm.sade.eperusteet.pdf.dto.enums.KoulutusOsanKoulutustyyppi;
import fi.vm.sade.eperusteet.pdf.dto.enums.KoulutusTyyppi;
import fi.vm.sade.eperusteet.pdf.dto.eperusteet.peruste.PerusteKaikkiDto;
import fi.vm.sade.eperusteet.pdf.dto.eperusteet.peruste.PerusteenOsaViiteDto;
import fi.vm.sade.eperusteet.pdf.dto.eperusteet.telmavalmentava.TelmaValmentavaSisaltoDto;
import fi.vm.sade.eperusteet.pdf.dto.eperusteet.tuva.KoulutuksenOsaDto;
import fi.vm.sade.eperusteet.pdf.dto.eperusteet.tuva.KoulutuksenOsaTavoiteRyhmaDto;
import fi.vm.sade.eperusteet.pdf.dto.eperusteet.tuva.TutkintoonvalmentavaSisaltoDto;
import fi.vm.sade.eperusteet.pdf.service.amosaa.AmosaaDokumenttiBuilderServiceImpl;
import fi.vm.sade.eperusteet.pdf.service.eperusteet.EperusteetDokumenttiBuilderServiceImpl;
import fi.vm.sade.eperusteet.pdf.utils.CharapterNumberGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.util.List;

import static fi.vm.sade.eperusteet.pdf.dto.common.LokalisoituTekstiDto.of;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KoulutuksenOsaTulostusTest {

    private static final String RYHMAT = "Ensimmäinen ryhmäTavoite A1Tavoite A2Toinen ryhmäTavoite B1";
    private static final String TUVA_TAVOITE = "TUVA-tavoite";
    private static final LocalizedMessagesService MESSAGES = (key, kieli) -> switch (key) {
        case "docgen.koulutustyyppi.title" -> "Koulutustyyppi";
        case "docgen.koulutuksenOsa.koulutustyyppi.telma" -> "Telma";
        case "docgen.koulutuksenOsa.koulutustyyppi.perusopetus" -> "Perusopetus";
        case "docgen.osaamistavoitteet" -> "Osaamistavoitteet";
        case "docgen.info.opiskelija" -> "Opiskelija";
        default -> key;
    };

    @Test
    void telmaPerusteTulostaaTavoiteryhmatIlmanOpiskelijaOtsikkoa() throws Exception {
        var osa = koulutuksenOsa(KoulutusTyyppi.TELMA_VALMENTAVA);
        osa.setKoulutusOsanKoulutustyyppi(KoulutusOsanKoulutustyyppi.TELMA);
        String teksti = tulostaPerusteenOsa(KoulutusTyyppi.TELMA_VALMENTAVA, osa);
        assertTrue(teksti.contains("Osaamistavoitteet" + RYHMAT), teksti);
        assertFalse(teksti.contains("Opiskelija"), teksti);
        assertFalse(teksti.contains("Koulutustyyppi"), teksti);
        assertFalse(teksti.contains("Telma"), teksti);
    }

    @Test
    void amosaanTelmaTulostaaTavoiteryhmatJaPaikallisenTavoitekuvauksen() throws Exception {
        String teksti = tulostaAmosaanOsa(KoulutusTyyppi.TELMA_VALMENTAVA, koulutuksenOsa(KoulutusTyyppi.TELMA_VALMENTAVA), false);
        assertTrue(teksti.contains("Osaamistavoitteet" + RYHMAT + "Paikallinen tavoitekuvaus"), teksti);
        assertFalse(teksti.contains("Opiskelija"), teksti);
    }

    @Test
    void tuvaSailyttaaRyhmittelemattomatTavoitteet() throws Exception {
        var osa = koulutuksenOsa(KoulutusTyyppi.TUTKINTOONVALMENTAVA);
        osa.setKoulutusOsanKoulutustyyppi(KoulutusOsanKoulutustyyppi.PERUSOPETUS);
        String peruste = tulostaPerusteenOsa(KoulutusTyyppi.TUTKINTOONVALMENTAVA, osa);
        assertTrue(peruste.contains("KoulutustyyppiPerusopetus"), peruste);
        assertTrue(peruste.contains("Opiskelija" + TUVA_TAVOITE), peruste);
        String amosaa = tulostaAmosaanOsa(KoulutusTyyppi.TUTKINTOONVALMENTAVA, osa, true);
        assertTrue(amosaa.contains("Opiskelija" + TUVA_TAVOITE + "Paikallinen tavoite"), amosaa);
    }

    @Test
    void tyhjaListaJaPaikallinenTavoitekuvausEivatSaaOpiskelijaOtsikkoa() throws Exception {
        var osa = new KoulutuksenOsaDto();
        osa.setId(1L);
        osa.setTavoitteet(List.of());

        String peruste = tulostaPerusteenOsa(KoulutusTyyppi.TUTKINTOONVALMENTAVA, osa);
        assertFalse(peruste.contains("Opiskelija"), peruste);
        String amosaa = tulostaAmosaanOsa(KoulutusTyyppi.TELMA_VALMENTAVA, osa, false);
        assertTrue(amosaa.contains("Paikallinen tavoitekuvaus"), amosaa);
        assertFalse(amosaa.contains("Opiskelija"), amosaa);
    }

    @Test
    void amosaanRyhmittelematonPaikallinenTavoiteSaaOpiskelijaOtsikon() throws Exception {
        var osa = new KoulutuksenOsaDto();
        osa.setId(1L);
        osa.setTavoitteet(List.of());

        String amosaa = tulostaAmosaanOsa(KoulutusTyyppi.TELMA_VALMENTAVA, osa, true);
        assertTrue(amosaa.contains("OpiskelijaPaikallinen tavoite"), amosaa);
    }

    private static String tulostaPerusteenOsa(KoulutusTyyppi koulutustyyppi, KoulutuksenOsaDto osa) throws ParserConfigurationException {
        DokumenttiPeruste dokumentti = new DokumenttiPeruste();
        alustaDokumentti(dokumentti, koulutustyyppi);
        PerusteenOsaViiteDto.Laaja viite = new PerusteenOsaViiteDto.Laaja();
        viite.setLapset(List.of());

        var generaattori = new EperusteetDokumenttiBuilderServiceImpl();
        ReflectionTestUtils.setField(generaattori, "messages", MESSAGES);
        ReflectionTestUtils.invokeMethod(generaattori, "addKoulutuksenOsa", dokumentti, osa, osa, viite);
        return dokumentti.getBodyElement().getTextContent();
    }

    private static String tulostaAmosaanOsa(KoulutusTyyppi koulutustyyppi, KoulutuksenOsaDto perusteenOsa, boolean paikallisetTavoitteet)
            throws ParserConfigurationException {
        DokumenttiAmosaa dokumentti = new DokumenttiAmosaa();
        alustaDokumentti(dokumentti, koulutustyyppi);
        var ops = new OpetussuunnitelmaKaikkiDto();
        ops.setKoulutustyyppi(koulutustyyppi);
        dokumentti.setOpetussuunnitelma(ops);

        var perusteenViite = new PerusteenOsaViiteDto.Laaja();
        perusteenViite.setPerusteenOsa(perusteenOsa);
        perusteenViite.setLapset(List.of());
        if (koulutustyyppi == KoulutusTyyppi.TELMA_VALMENTAVA) {
            dokumentti.getPeruste().setTelmaValmentavaSisalto(new TelmaValmentavaSisaltoDto(null, perusteenViite));
        } else {
            dokumentti.getPeruste().setTuvasisalto(new TutkintoonvalmentavaSisaltoDto(null, perusteenViite));
        }

        var tarkennus = new KoulutuksenosanPaikallinenTarkennusDto();
        if (paikallisetTavoitteet) {
            tarkennus.setTavoitteet(List.of(of("Paikallinen tavoite")));
        }
        tarkennus.setTavoitteetKuvaus(of("Paikallinen tavoitekuvaus"));
        var paikallinenOsa = new fi.vm.sade.eperusteet.pdf.dto.amosaa.teksti.KoulutuksenOsaDto();
        paikallinenOsa.setPaikallinenTarkennus(tarkennus);
        var paikallinenViite = new SisaltoViiteExportDto();
        paikallinenViite.setPerusteenOsaId(perusteenOsa.getId());
        paikallinenViite.setKoulutuksenosa(paikallinenOsa);

        var generaattori = new AmosaaDokumenttiBuilderServiceImpl();
        ReflectionTestUtils.setField(generaattori, "messages", MESSAGES);
        ReflectionTestUtils.invokeMethod(generaattori, "addKoulutuksenosa", dokumentti, paikallinenViite);
        return dokumentti.getBodyElement().getTextContent();
    }

    private static void alustaDokumentti(DokumenttiBase dokumentti, KoulutusTyyppi koulutustyyppi) throws ParserConfigurationException {
        var xml = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        var body = xml.createElement("body");
        xml.appendChild(body);
        dokumentti.setDocument(xml);
        dokumentti.setBodyElement(body);
        dokumentti.setKieli(Kieli.FI);
        dokumentti.setGenerator(new CharapterNumberGenerator());
        var peruste = new PerusteKaikkiDto();
        peruste.setKoulutustyyppi(koulutustyyppi.toString());
        dokumentti.setPeruste(peruste);
    }

    private static KoulutuksenOsaDto koulutuksenOsa(KoulutusTyyppi koulutustyyppi) {
        var osa = new KoulutuksenOsaDto();
        osa.setId(1L);
        if (koulutustyyppi == KoulutusTyyppi.TELMA_VALMENTAVA) {
            osa.setTavoitteet(List.of());
            osa.setTavoiteryhmat(List.of(
                    new KoulutuksenOsaTavoiteRyhmaDto(1L, of("Ensimmäinen ryhmä"), List.of(of("Tavoite A1"), of("Tavoite A2"))),
                    new KoulutuksenOsaTavoiteRyhmaDto(2L, of("Toinen ryhmä"), List.of(of("Tavoite B1")))));
        } else {
            osa.setTavoitteet(List.of(of(TUVA_TAVOITE)));
        }
        return osa;
    }
}
