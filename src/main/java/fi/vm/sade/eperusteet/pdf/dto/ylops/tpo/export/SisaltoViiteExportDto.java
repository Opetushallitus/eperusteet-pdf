package fi.vm.sade.eperusteet.pdf.dto.ylops.tpo.export;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import fi.vm.sade.eperusteet.pdf.dto.ylops.teksti.TekstiKappaleDto;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Ylopsin TPO-opetussuunnitelman taiteenalarakenteen solmu. Lapset ovat perusteen järjestyksessä.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SisaltoViiteExportDto {

    public static final String TAITEENALA = "TAITEENALA";
    public static final String TAITEENALAN_VAIHE = "TAITEENALAN_VAIHE";
    public static final String TEKSTIKAPPALE = "TEKSTIKAPPALE";
    public static final String TAITEEN_OPINTOKOKONAISUUS = "TAITEEN_OPINTOKOKONAISUUS";

    private Long id;
    private String tyyppi;
    private Long perusteenOsaId;
    private boolean naytaPerusteenTeksti;

    private TaiteenalaExportDto taiteenala;
    private TaiteenalanVaiheExportDto vaihe;
    private TaiteenOpintokokonaisuusExportDto opintokokonaisuus;

    private TekstiKappaleDto tekstiKappale;
    private TekstiKappaleDto perusteenTekstikappale;

    private List<SisaltoViiteExportDto> lapset = new ArrayList<>();
}
