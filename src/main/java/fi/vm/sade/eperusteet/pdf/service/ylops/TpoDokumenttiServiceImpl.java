package fi.vm.sade.eperusteet.pdf.service.ylops;

import fi.vm.sade.eperusteet.pdf.dto.common.LokalisoituTekstiDto;
import fi.vm.sade.eperusteet.pdf.dto.dokumentti.DokumenttiRivi;
import fi.vm.sade.eperusteet.pdf.dto.dokumentti.DokumenttiTaulukko;
import fi.vm.sade.eperusteet.pdf.dto.dokumentti.DokumenttiYlops;
import fi.vm.sade.eperusteet.pdf.dto.enums.DokumenttiRiviTyyppi;
import fi.vm.sade.eperusteet.pdf.dto.enums.TavoiteAlueTyyppi;
import fi.vm.sade.eperusteet.pdf.dto.eperusteet.KevytTekstiKappaleDto;
import fi.vm.sade.eperusteet.pdf.dto.eperusteet.tutkinnonrakenne.KoodiDto;
import fi.vm.sade.eperusteet.pdf.dto.eperusteet.vst.TavoiteAlueDto;
import fi.vm.sade.eperusteet.pdf.dto.ylops.ops.VapaatekstiPaikallinentarkennusDto;
import fi.vm.sade.eperusteet.pdf.dto.ylops.tpo.export.PerusteTpoTaiteenalaSisaltoDto;
import fi.vm.sade.eperusteet.pdf.dto.ylops.tpo.export.PerusteTpoVaiheSisaltoDto;
import fi.vm.sade.eperusteet.pdf.dto.ylops.tpo.export.SisaltoViiteExportDto;
import fi.vm.sade.eperusteet.pdf.dto.ylops.tpo.export.TaiteenOpintokokonaisuusExportDto;
import fi.vm.sade.eperusteet.pdf.dto.ylops.tpo.export.TaiteenalaExportDto;
import fi.vm.sade.eperusteet.pdf.dto.ylops.tpo.export.TaiteenalanVaiheExportDto;
import fi.vm.sade.eperusteet.pdf.dto.enums.LaajuusYksikko;
import fi.vm.sade.eperusteet.pdf.dto.ylops.tpo.export.TavoitealueValintaDto;
import fi.vm.sade.eperusteet.pdf.dto.ylops.tpo.export.TpoSisaltoExportDto;
import fi.vm.sade.eperusteet.pdf.service.LocalizedMessagesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.ObjectUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static fi.vm.sade.eperusteet.pdf.utils.DokumenttiUtils.addHeader;
import static fi.vm.sade.eperusteet.pdf.utils.DokumenttiUtils.addLokalisoituteksti;
import static fi.vm.sade.eperusteet.pdf.utils.DokumenttiUtils.addStringList;
import static fi.vm.sade.eperusteet.pdf.utils.DokumenttiUtils.addTeksti;
import static fi.vm.sade.eperusteet.pdf.utils.DokumenttiUtils.getTextString;
import static fi.vm.sade.eperusteet.pdf.utils.DokumenttiUtils.hasLokalisoituteksti;
import static fi.vm.sade.eperusteet.pdf.utils.DokumenttiUtils.laajuusVali;
import static fi.vm.sade.eperusteet.pdf.utils.DokumenttiUtils.selectLaajuusYksikkoMessage;
import static fi.vm.sade.eperusteet.pdf.utils.DokumenttiUtils.tagTeksti;

@Service
public class TpoDokumenttiServiceImpl implements TpoDokumenttiService {

    @Autowired
    private LocalizedMessagesService messages;

    @Override
    public void addTpoSisalto(DokumenttiYlops docBase) {
        TpoSisaltoExportDto export = docBase.getOps().getTpo();
        if (export == null || export.getSisalto() == null) {
            return;
        }

        lapset(export.getSisalto(), SisaltoViiteExportDto.TAITEENALA)
                .forEach(taiteenala -> addTaiteenala(docBase, taiteenala));
    }

    private List<SisaltoViiteExportDto> lapset(SisaltoViiteExportDto solmu, String tyyppi) {
        if (solmu == null || CollectionUtils.isEmpty(solmu.getLapset())) {
            return new ArrayList<>();
        }
        return solmu.getLapset().stream()
                .filter(Objects::nonNull)
                .filter(lapsi -> tyyppi.equals(lapsi.getTyyppi()))
                .collect(Collectors.toList());
    }

    private void addTaiteenala(DokumenttiYlops docBase, SisaltoViiteExportDto solmu) {
        TaiteenalaExportDto taiteenala = solmu.getTaiteenala();
        if (taiteenala == null) {
            return;
        }
        addHeader(docBase, getTextString(docBase, taiteenala.getNimi()));

        PerusteTpoTaiteenalaSisaltoDto peruste = taiteenala.getPerusteenTaiteenala();
        if (peruste != null) {
            addDiv(docBase, peruste.getTeksti());
            addTaiteenalaSisalto(docBase, peruste.getAikuistenOpetus(), "docgen.taiteenala.aikuisten-opetus");
            addTaiteenalaSisalto(docBase, peruste.getKasvatus(), "docgen.taiteenala.kasvatus");
            addTaiteenalaSisalto(docBase, peruste.getOppimisenArviointiOpetuksessa(), "docgen.taiteenala.oppimisen-arvionti");
            addTaiteenalaSisalto(docBase, peruste.getTeemaopinnot(), "docgen.taiteenala.teemaopinnot");
            addTaiteenalaSisalto(docBase, peruste.getTyotavatOpetuksessa(), "docgen.taiteenala.tyotavat");
            addTaiteenalaSisalto(docBase, peruste.getYhteisetOpinnot(), "docgen.taiteenala.yhteiset-opinnot");
            addVapaatTekstit(docBase, peruste.getVapaatTekstit());
        }

        addPaikallinenTarkennus(docBase, taiteenala.getPaikallinenTarkennus());

        docBase.getGenerator().increaseDepth();
        if (!CollectionUtils.isEmpty(solmu.getLapset())) {
            solmu.getLapset().stream()
                    .filter(Objects::nonNull)
                    .forEach(lapsi -> {
                        if (SisaltoViiteExportDto.TEKSTIKAPPALE.equals(lapsi.getTyyppi())) {
                            addTekstikappale(docBase, lapsi);
                        } else if (SisaltoViiteExportDto.TAITEENALAN_VAIHE.equals(lapsi.getTyyppi()) && lapsi.getVaihe() != null) {
                            addVaihe(docBase, lapsi.getVaihe(), lapset(lapsi, SisaltoViiteExportDto.TAITEEN_OPINTOKOKONAISUUS).stream()
                                    .map(SisaltoViiteExportDto::getOpintokokonaisuus)
                                    .filter(Objects::nonNull)
                                    .collect(Collectors.toList()));
                        }
                    });
        }
        docBase.getGenerator().decreaseDepth();
        docBase.getGenerator().increaseNumber();
    }

    private void addTekstikappale(DokumenttiYlops docBase, SisaltoViiteExportDto solmu) {
        LokalisoituTekstiDto nimi = solmu.getPerusteenTekstikappale() != null
                ? solmu.getPerusteenTekstikappale().getNimi()
                : solmu.getTekstiKappale() != null ? solmu.getTekstiKappale().getNimi() : null;
        addHeader(docBase, getTextString(docBase, nimi));

        if (solmu.isNaytaPerusteenTeksti() && solmu.getPerusteenTekstikappale() != null) {
            addDiv(docBase, solmu.getPerusteenTekstikappale().getTeksti());
        }
        if (solmu.getTekstiKappale() != null) {
            addPaikallinenTarkennus(docBase, solmu.getTekstiKappale().getTeksti());
        }

        docBase.getGenerator().increaseDepth();
        lapset(solmu, SisaltoViiteExportDto.TEKSTIKAPPALE).forEach(lapsi -> addTekstikappale(docBase, lapsi));
        docBase.getGenerator().decreaseDepth();
        docBase.getGenerator().increaseNumber();
    }

    private void addVaihe(DokumenttiYlops docBase, TaiteenalanVaiheExportDto vaihe, List<TaiteenOpintokokonaisuusExportDto> opintokokonaisuudet) {
        PerusteTpoVaiheSisaltoDto peruste = vaihe.getPerusteenVaihe();
        addHeader(docBase, vaiheNimi(docBase, vaihe));

        if (peruste != null) {
            addDiv(docBase, peruste.getKuvaus());

            if (!CollectionUtils.isEmpty(peruste.getTavoitealueet())) {
                addTeksti(docBase, messages.translate("docgen.tavoitealueet.title", docBase.getKieli()), "h5");
                addTavoitealueetTaulukko(docBase, peruste.getTavoitealueet(), false);
            }

            if (!CollectionUtils.isEmpty(peruste.getVapaatTekstit())) {
                peruste.getVapaatTekstit().stream()
                        .filter(Objects::nonNull)
                        .forEach(vapaaTeksti -> {
                            addTeksti(docBase, getTextString(docBase, vapaaTeksti.getNimi()), "h5");
                            addDiv(docBase, vapaaTeksti.getTeksti());
                            addPaikallinenTarkennus(docBase, vapaanTekstinTarkennus(vaihe, vapaaTeksti.getId()));
                        });
            }
        }

        docBase.getGenerator().increaseDepth();
        opintokokonaisuudet.forEach(opintokokonaisuus -> addOpintokokonaisuus(docBase, vaihe, opintokokonaisuus));
        docBase.getGenerator().decreaseDepth();

        docBase.getGenerator().increaseNumber();
    }

    private void addOpintokokonaisuus(DokumenttiYlops docBase, TaiteenalanVaiheExportDto vaihe, TaiteenOpintokokonaisuusExportDto opintokokonaisuus) {
        addHeader(docBase, opintokokonaisuusNimi(docBase, vaihe, opintokokonaisuus));

        if (hasTeksti(docBase, opintokokonaisuus.getKuvaus())) {
            addLokalisoituteksti(docBase, opintokokonaisuus.getKuvaus(), "div");
        }

        List<TavoiteAlueDto> tavoitealueet = valitutTavoitealueet(opintokokonaisuus);
        if (!CollectionUtils.isEmpty(tavoitealueet)) {
            addTavoitealueetTaulukko(docBase, tavoitealueet, true);
        }

        if (hasTeksti(docBase, opintokokonaisuus.getKeskeisetSisallot())) {
            addTeksti(docBase, messages.translate("docgen.keskeiset-sisallot.title", docBase.getKieli()), "h6");
            addLokalisoituteksti(docBase, opintokokonaisuus.getKeskeisetSisallot(), "div");
        }

        docBase.getGenerator().increaseNumber();
    }


    private void addTavoitealueetTaulukko(DokumenttiYlops docBase, List<TavoiteAlueDto> tavoitealueet, boolean naytaValittuOtsikko) {
        DokumenttiTaulukko taulukko = null;
        boolean ryhmanAlla = false;
        for (TavoiteAlueDto tavoitealue : tavoitealueet) {
            if (tavoitealue == null) {
                continue;
            }
            if (vainTavoitteita(tavoitealue)) {
                taulukko = suljeTavoitealueTaulukko(docBase, taulukko);
                lisaaTavoitteetTekstina(docBase, tavoitealue);
                if (naytaValittuOtsikko && TavoiteAlueTyyppi.OTSIKKO.equals(tavoitealue.getTavoiteAlueTyyppi())) {
                    ryhmanAlla = true;
                }
                continue;
            }
            if (taulukko == null) {
                taulukko = new DokumenttiTaulukko();
                taulukko.addOtsikkosarakkeet(
                        messages.translate("docgen.tavoitteet.title", docBase.getKieli()),
                        messages.translate("docgen.keskeiset-sisaltoalueet.title", docBase.getKieli()));
            }

            DokumenttiRivi rivi = new DokumenttiRivi();

            if (TavoiteAlueTyyppi.OTSIKKO.equals(tavoitealue.getTavoiteAlueTyyppi())) {
                rivi.addSarake(tavoitealue.getOtsikko() != null
                        ? getTextString(docBase, tavoitealue.getOtsikko().getNimi())
                        : "");
                rivi.setColspan(2);
                rivi.setTyyppi(DokumenttiRiviTyyppi.SUBHEADER);
                if (naytaValittuOtsikko) {
                    ryhmanAlla = true;
                }
                taulukko.addRivi(rivi);
                lisaaOtsikonTavoitteet(docBase, taulukko, tavoitealue, naytaValittuOtsikko);
                continue;
            }

            if (TavoiteAlueTyyppi.TAVOITESISALTOALUE.equals(tavoitealue.getTavoiteAlueTyyppi())) {
                boolean onTavoitteita = !CollectionUtils.isEmpty(tavoitealue.getTavoitteet());
                String otsikko = tavoitealue.getOtsikko() != null
                        ? getTextString(docBase, tavoitealue.getOtsikko().getNimi())
                        : "";
                boolean naytaAlueenOtsikko = naytaValittuOtsikko
                        && StringUtils.hasText(otsikko)
                        && (!ryhmanAlla || !onTavoitteita);

                StringBuilder tavoitteet = new StringBuilder();
                if (naytaAlueenOtsikko) {
                    tavoitteet.append(sisennetty(tagTeksti(otsikko, "div"), ryhmanAlla));
                }
                String johdanto = johdantoTeksti(docBase, tavoitealue);
                if (johdanto != null) {
                    tavoitteet.append(sisennetty(tagTeksti(johdanto, "div"), ryhmanAlla));
                }
                if (onTavoitteita) {
                    boolean sisennys = naytaValittuOtsikko && (ryhmanAlla || naytaAlueenOtsikko);
                    for (KoodiDto tavoite : tavoitealue.getTavoitteet()) {
                        if (tavoite == null) {
                            continue;
                        }
                        String teksti = tagTeksti(getTextString(docBase, tavoite.getNimi()), "div");
                        tavoitteet.append(sisennetty(teksti, sisennys));
                    }
                }

                StringBuilder sisaltoalueet = new StringBuilder();
                if (!CollectionUtils.isEmpty(tavoitealue.getKeskeisetSisaltoalueet())) {
                    tavoitealue.getKeskeisetSisaltoalueet().stream()
                            .filter(Objects::nonNull)
                            .forEach(sisaltoalue -> sisaltoalueet.append(tagTeksti(getTextString(docBase, sisaltoalue), "div")));
                }

                rivi.addSarake(tavoitteet.toString(), sisaltoalueet.toString());
            }

            taulukko.addRivi(rivi);
        }

        suljeTavoitealueTaulukko(docBase, taulukko);
    }

    private DokumenttiTaulukko suljeTavoitealueTaulukko(DokumenttiYlops docBase, DokumenttiTaulukko taulukko) {
        if (taulukko != null) {
            taulukko.addToDokumentti(docBase);
        }
        return null;
    }

    private void lisaaOtsikonTavoitteet(DokumenttiYlops docBase, DokumenttiTaulukko taulukko, TavoiteAlueDto tavoitealue, boolean sisennys) {
        String johdanto = johdantoTeksti(docBase, tavoitealue);
        if (CollectionUtils.isEmpty(tavoitealue.getTavoitteet()) && johdanto == null) {
            return;
        }
        StringBuilder tavoitteet = new StringBuilder();
        if (johdanto != null) {
            tavoitteet.append(sisennetty(tagTeksti(johdanto, "div"), sisennys));
        }
        if (tavoitealue.getTavoitteet() != null) {
            for (KoodiDto tavoite : tavoitealue.getTavoitteet()) {
                if (tavoite == null) {
                    continue;
                }
                String teksti = tagTeksti(getTextString(docBase, tavoite.getNimi()), "div");
                tavoitteet.append(sisennetty(teksti, sisennys));
            }
        }
        StringBuilder sisaltoalueet = new StringBuilder();
        if (!CollectionUtils.isEmpty(tavoitealue.getKeskeisetSisaltoalueet())) {
            tavoitealue.getKeskeisetSisaltoalueet().stream()
                    .filter(Objects::nonNull)
                    .forEach(sisaltoalue -> sisaltoalueet.append(tagTeksti(getTextString(docBase, sisaltoalue), "div")));
        }
        DokumenttiRivi tavoiteRivi = new DokumenttiRivi();
        tavoiteRivi.addSarake(tavoitteet.toString(), sisaltoalueet.toString());
        taulukko.addRivi(tavoiteRivi);
    }

    private void lisaaTavoitteetTekstina(DokumenttiYlops docBase, TavoiteAlueDto tavoitealue) {
        if (tavoitealue.getOtsikko() != null) {
            String otsikko = getTextString(docBase, tavoitealue.getOtsikko().getNimi());
            if (otsikko != null && !otsikko.isBlank()) {
                addTeksti(docBase, otsikko, "p");
            }
        }
        String johdanto = johdantoTeksti(docBase, tavoitealue);
        if (johdanto != null) {
            addTeksti(docBase, johdanto, "p");
        }
        List<String> tavoitteet = new ArrayList<>();
        if (tavoitealue.getTavoitteet() != null) {
            for (var tavoite : tavoitealue.getTavoitteet()) {
                if (tavoite == null) {
                    continue;
                }
                String teksti = getTextString(docBase, tavoite.getNimi());
                if (teksti != null && !teksti.isBlank()) {
                    tavoitteet.add(teksti);
                }
            }
        }
        if (!tavoitteet.isEmpty()) {
            addStringList(docBase, tavoitteet);
        }
    }

    private boolean vainTavoitteita(TavoiteAlueDto tavoitealue) {
        return !CollectionUtils.isEmpty(tavoitealue.getTavoitteet())
                && CollectionUtils.isEmpty(tavoitealue.getKeskeisetSisaltoalueet());
    }

    private String johdantoTeksti(DokumenttiYlops docBase, TavoiteAlueDto tavoitealue) {
        if (tavoitealue == null || tavoitealue.getTavoitteidenJohdanto() == null) {
            return null;
        }
        String teksti = getTextString(docBase, tavoitealue.getTavoitteidenJohdanto());
        if (teksti == null || teksti.isBlank()) {
            return null;
        }
        return teksti;
    }

    private String sisennetty(String teksti, boolean sisennys) {
        if (!sisennys) {
            return teksti;
        }
        return "<div style=\"margin-left:12pt\">" + teksti + "</div>";
    }

    private List<TavoiteAlueDto> valitutTavoitealueet(TaiteenOpintokokonaisuusExportDto opintokokonaisuus) {
        List<TavoiteAlueDto> alueet = opintokokonaisuus.getTavoitealueet();
        if (CollectionUtils.isEmpty(alueet) || CollectionUtils.isEmpty(opintokokonaisuus.getTavoitealueValinnat())) {
            return alueet;
        }

        Map<Long, Set<String>> urit = new HashMap<>();
        for (TavoitealueValintaDto valinta : opintokokonaisuus.getTavoitealueValinnat()) {
            if (valinta == null || valinta.getTavoitealueId() == null || !StringUtils.hasText(valinta.getKoodiUri())) {
                continue;
            }
            urit.computeIfAbsent(valinta.getTavoitealueId(), id -> new HashSet<>()).add(valinta.getKoodiUri());
        }

        return alueet.stream()
                .filter(alue -> alue != null && urit.containsKey(alue.getId()))
                .map(alue -> {
                    Set<String> valitut = urit.get(alue.getId());
                    List<KoodiDto> tavoitteet = alue.getTavoitteet() == null
                            ? new ArrayList<>()
                            : alue.getTavoitteet().stream()
                                    .filter(tavoite -> tavoite != null && valitut.contains(tavoite.getUri()))
                                    .collect(Collectors.toList());
                    return TavoiteAlueDto.builder()
                            .id(alue.getId())
                            .tavoiteAlueTyyppi(alue.getTavoiteAlueTyyppi())
                            .otsikko(alue.getOtsikko())
                            .tavoitteidenJohdanto(alue.getTavoitteidenJohdanto())
                            .tavoitteet(tavoitteet)
                            .keskeisetSisaltoalueet(alue.getKeskeisetSisaltoalueet() == null
                                    ? new ArrayList<>()
                                    : new ArrayList<>(alue.getKeskeisetSisaltoalueet()))
                            .build();
                })
                .collect(Collectors.toList());
    }

    private void addTaiteenalaSisalto(DokumenttiYlops docBase, KevytTekstiKappaleDto tekstiKappale, String placeholder) {
        if (tekstiKappale == null || !hasTeksti(docBase, tekstiKappale.getTeksti())) {
            return;
        }
        String otsikko = getTextString(docBase, tekstiKappale.getNimi());
        addTeksti(docBase, !ObjectUtils.isEmpty(otsikko) ? otsikko : messages.translate(placeholder, docBase.getKieli()), "h5");
        addTeksti(docBase, getTextString(docBase, tekstiKappale.getTeksti()), "div");
    }

    private void addVapaatTekstit(DokumenttiYlops docBase, List<KevytTekstiKappaleDto> vapaatTekstit) {
        if (CollectionUtils.isEmpty(vapaatTekstit)) {
            return;
        }
        vapaatTekstit.stream()
                .filter(Objects::nonNull)
                .forEach(vapaaTeksti -> {
                    addTeksti(docBase, getTextString(docBase, vapaaTeksti.getNimi()), "h5");
                    addDiv(docBase, vapaaTeksti.getTeksti());
                });
    }

    private void addPaikallinenTarkennus(DokumenttiYlops docBase, LokalisoituTekstiDto tarkennus) {
        if (hasTeksti(docBase, tarkennus)) {
            addTeksti(docBase, messages.translate("paikallinen-tarkennus", docBase.getKieli()), "h6");
            addLokalisoituteksti(docBase, tarkennus, "div");
        }
    }

    private void addDiv(DokumenttiYlops docBase, LokalisoituTekstiDto teksti) {
        if (hasTeksti(docBase, teksti)) {
            addTeksti(docBase, getTextString(docBase, teksti), "div");
        }
    }

    private boolean hasTeksti(DokumenttiYlops docBase, LokalisoituTekstiDto teksti) {
        return hasLokalisoituteksti(docBase, teksti) && !ObjectUtils.isEmpty(getTextString(docBase, teksti));
    }

    private LokalisoituTekstiDto vapaanTekstinTarkennus(TaiteenalanVaiheExportDto vaihe, Long perusteenVapaaTekstiId) {
        if (perusteenVapaaTekstiId == null || CollectionUtils.isEmpty(vaihe.getVapaatTekstit())) {
            return null;
        }
        return vaihe.getVapaatTekstit().stream()
                .filter(Objects::nonNull)
                .filter(vapaa -> perusteenVapaaTekstiId.equals(vapaa.getPerusteenVapaaTekstiId()))
                .map(VapaatekstiPaikallinentarkennusDto::getPaikallinenTarkennus)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private String vaiheNimi(DokumenttiYlops docBase, TaiteenalanVaiheExportDto vaihe) {
        String nimi = getTextString(docBase, vaihe.getNimi());
        if (ObjectUtils.isEmpty(nimi)) {
            nimi = messages.translate("docgen.taiteenala.nimeton-vaihe", docBase.getKieli());
        }
        String laajuus = vaihe.getPerusteenVaihe() != null
                ? laajuusVali(vaihe.getPerusteenVaihe().getMinimiLaajuus(), vaihe.getPerusteenVaihe().getLaajuus())
                : null;
        if (laajuus != null) {
            nimi += ", " + laajuus + " " + laajuusYksikko(docBase, vaihe);
        }
        return nimi;
    }

    private String opintokokonaisuusNimi(DokumenttiYlops docBase, TaiteenalanVaiheExportDto vaihe, TaiteenOpintokokonaisuusExportDto opintokokonaisuus) {
        String nimi = getTextString(docBase, opintokokonaisuus.getNimi());
        if (ObjectUtils.isEmpty(nimi)) {
            nimi = messages.translate("docgen.opintokokonaisuus.nimeton-opintokokonaisuus", docBase.getKieli());
        }
        String laajuus = laajuusVali(opintokokonaisuus.getMinimiLaajuus(), opintokokonaisuus.getLaajuus());
        if (laajuus != null) {
            nimi += ", " + laajuus + " " + laajuusYksikko(docBase, vaihe);
        }
        return nimi;
    }

    private String laajuusYksikko(DokumenttiYlops docBase, TaiteenalanVaiheExportDto vaihe) {
        LaajuusYksikko yksikko = vaihe.getPerusteenVaihe() != null ? vaihe.getPerusteenVaihe().getLaajuusYksikko() : null;
        return messages.translate(selectLaajuusYksikkoMessage(yksikko), docBase.getKieli());
    }
}
