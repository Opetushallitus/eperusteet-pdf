package fi.vm.sade.eperusteet.pdf.utils;

import fi.vm.sade.eperusteet.pdf.dto.common.LokalisoituTekstiDto;
import fi.vm.sade.eperusteet.pdf.dto.dokumentti.DokumenttiAmosaa;
import fi.vm.sade.eperusteet.pdf.dto.dokumentti.DokumenttiBase;
import fi.vm.sade.eperusteet.pdf.dto.enums.DokumenttiTyyppi;
import fi.vm.sade.eperusteet.pdf.dto.enums.Kieli;
import fi.vm.sade.eperusteet.pdf.dto.enums.LaajuusYksikko;
import fi.vm.sade.eperusteet.pdf.dto.eperusteet.tuva.KoulutuksenOsaTavoiteRyhmaDto;
import fi.vm.sade.eperusteet.pdf.dto.ylops.teksti.TekstiosaDto;
import org.apache.commons.text.StringEscapeUtils;
import org.jsoup.Jsoup;
import org.jsoup.helper.W3CDom;
import org.jsoup.parser.Parser;
import org.springframework.util.StringUtils;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class DokumenttiUtils {

    public static String selectSubjectTranslationKey(DokumenttiTyyppi tyyppi) {
        if (tyyppi.equals(DokumenttiTyyppi.PERUSTE)) {
            return "docgen.meta.subject.peruste";
        } else if (tyyppi.equals(DokumenttiTyyppi.YLOPS) || tyyppi.equals(DokumenttiTyyppi.AMOSAA)) {
            return "docgen.meta.subject.ops";
        } else {
            return "docgen.meta.subject.kvliite";
        }
    }

    public static boolean hasLokalisoituteksti(DokumenttiBase docBase, LokalisoituTekstiDto lTeksti) {
        return lTeksti != null && lTeksti.getTekstit() != null && lTeksti.getTekstit().get(docBase.getKieli()) != null;
    }

    public static void addLokalisoituteksti(DokumenttiBase docBase, LokalisoituTekstiDto lTeksti, String tagi) {
        addLokalisoituteksti(docBase, lTeksti, tagi, null);
    }

    public static void addLokalisoituteksti(DokumenttiBase docBase, LokalisoituTekstiDto lokalisoituTekstiDto, String tagi, Element el) {
        if (getKielistettyTeksti(lokalisoituTekstiDto, docBase.getKieli()) != null) {
            String teksti = getKielistettyTeksti(lokalisoituTekstiDto, docBase.getKieli());
            teksti = "<" + tagi + ">" + cleanHtml(teksti) + "</" + tagi + ">";
            Node imported = importHtmlFragment(docBase.getDocument(), teksti);
            if (imported == null) {
                return;
            }
            if (el != null) {
                el.appendChild(imported);
            } else {
                docBase.getBodyElement().appendChild(imported);
            }
        }
    }

    public static void addTeksti(DokumenttiBase docBase, String teksti, String tagi) {
        addTeksti(docBase.getDocument(), teksti, tagi, docBase.getBodyElement());
    }

    public static void addTeksti(DokumenttiAmosaa docBase, String teksti, String tagi) {
        addTeksti(docBase.getDocument(), teksti, tagi, docBase.getBodyElement());
    }

    public static void addTeksti(DokumenttiBase docBase, String teksti, String tagi, Element element) {
        addTeksti(docBase.getDocument(), teksti, tagi, element);
    }

    public static void addTeksti(DokumenttiAmosaa docBase, String teksti, String tagi, Element element) {
        addTeksti(docBase.getDocument(), teksti, tagi, element);
    }

    public static void addTeksti(Document doc, String teksti, String tagi, Element element) {
        if (teksti != null) {
            teksti = cleanHtml(teksti);
            teksti = "<" + tagi + ">" + teksti + "</" + tagi + ">";
            Node imported = importHtmlFragment(doc, teksti);
            if (imported != null) {
                element.appendChild(imported);
            }
        }
    }

    public static Node importHtmlFragment(Document target, String html) {
        Node source = firstBodyChild(w3cFromJsoup(Jsoup.parseBodyFragment(html)));
        return source == null ? null : copyWithoutNamespace(target, source);
    }

    private static Document w3cFromJsoup(org.jsoup.nodes.Document jsoupDocument) {
        // XSLT templates match un-namespaced elements (match="div"). Jsoup W3CDom
        // defaults to the XHTML namespace, which FOP then drops from the page flow.
        return new W3CDom().namespaceAware(false).fromJsoup(jsoupDocument);
    }

    private static Node copyWithoutNamespace(Document target, Node source) {
        short type = source.getNodeType();
        if (type == Node.TEXT_NODE || type == Node.CDATA_SECTION_NODE) {
            return target.createTextNode(source.getTextContent());
        }
        if (type != Node.ELEMENT_NODE) {
            return null;
        }
        String name = source.getLocalName();
        if (name == null || name.isEmpty()) {
            name = source.getNodeName();
        }
        Element copy = target.createElement(name);
        if (source.getAttributes() != null) {
            for (int i = 0; i < source.getAttributes().getLength(); i++) {
                Node attr = source.getAttributes().item(i);
                String attrName = attr.getNodeName();
                if (attrName != null && !attrName.startsWith("xmlns")) {
                    copy.setAttribute(attrName, attr.getNodeValue());
                }
            }
        }
        Node child = source.getFirstChild();
        while (child != null) {
            Node copied = copyWithoutNamespace(target, child);
            if (copied != null) {
                copy.appendChild(copied);
            }
            child = child.getNextSibling();
        }
        return copy;
    }

    private static Node firstBodyChild(Document w3cDoc) {
        Element root = w3cDoc.getDocumentElement();
        if (root == null) {
            return null;
        }
        Element body = directChildElement(root, "body");
        Node parent = body != null ? body : root;
        Node child = parent.getFirstChild();
        while (child != null && isWhitespaceText(child)) {
            child = child.getNextSibling();
        }
        return child;
    }

    private static Element directChildElement(Element parent, String name) {
        Node child = parent.getFirstChild();
        while (child != null) {
            if (child.getNodeType() == Node.ELEMENT_NODE) {
                String childName = child.getLocalName() != null ? child.getLocalName() : child.getNodeName();
                if (name.equals(childName)) {
                    return (Element) child;
                }
            }
            child = child.getNextSibling();
        }
        return null;
    }

    private static boolean isWhitespaceText(Node node) {
        return node.getNodeType() == Node.TEXT_NODE
                && (node.getTextContent() == null || node.getTextContent().trim().isEmpty());
    }

    public static String tagTeksti(String teksti, String tagi) {
        if (teksti != null) {

            teksti = cleanHtml(teksti);
            return "<" + tagi + ">" + teksti + "</" + tagi + ">";
        }
        return "<" + tagi + "></" + tagi + ">";
    }

    public static void addHeader(DokumenttiBase docBase, String text) {
        addHeader(docBase, text, null);
    }

    public static void addHeaderNoNumber(DokumenttiBase docBase, String text) {
        addHeader(docBase, text, null, false);
    }

    public static void addHeaderForceMenu(DokumenttiBase docBase, String text) {
        addHeader(docBase, text, null, true, true);
    }

    public static void addHeader(DokumenttiBase docBase, String text, String id) {
        addHeader(docBase, text, id, true, false);
    }

    public static void addHeader(DokumenttiBase docBase, String text, boolean showHeaderNumber) {
        addHeader(docBase, text, null, showHeaderNumber, false);
    }

    public static void addHeader(DokumenttiBase docBase, String text, boolean showHeaderNumber, boolean showInMenu) {
        addHeader(docBase, text, null, showHeaderNumber, showInMenu);
    }

    public static void addHeader(DokumenttiBase docBase, String text, String id, boolean showHeaderNumber) {
        addHeader(docBase, text, id, showHeaderNumber, false);
    }

    public static void addHeader(DokumenttiBase docBase, String text, String id, boolean showHeaderNumber, boolean showInMenu) {
        if (text != null) {
            Element header = docBase.getDocument().createElement("h" + docBase.getGenerator().getDepth());
            header.setAttribute("number", docBase.getGenerator().generateNumber());
            header.setAttribute("showHeaderNumber", showHeaderNumber + "");
            header.setAttribute("showInMenu", (docBase.getGenerator().getDepth() < 5 || showInMenu) + "");
            header.appendChild(docBase.getDocument().createTextNode(cleanHtml(text)));
            if (id != null) {
                header.setAttribute("id", id);
            }
            docBase.getBodyElement().appendChild(header);
        }
    }

    public static String getTextString(DokumenttiBase docBase, LokalisoituTekstiDto lokalisoituTekstiDto) {
        return getTextString(docBase.getKieli(), lokalisoituTekstiDto);
    }

    public static boolean sisaltaaDokumentinKielenSisallon(DokumenttiBase docBase, LokalisoituTekstiDto lokalisoituTekstiDto) {
        return lokalisoituTekstiDto != null
            && lokalisoituTekstiDto.getTekstit() != null
            && lokalisoituTekstiDto.getTekstit().get(docBase.getKieli()) != null
            && !lokalisoituTekstiDto.getTekstit().get(docBase.getKieli()).isEmpty();
    }

    public static String getTextString(Kieli kieli, LokalisoituTekstiDto lokalisoituTekstiDto) {
        if (getKielistettyTeksti(lokalisoituTekstiDto, kieli) != null) {
            return cleanHtml(getKielistettyTeksti(lokalisoituTekstiDto, kieli));
        } else {
            return "";
        }
    }

    public static boolean hasVisibleContent(String html) {
        if (html == null || html.isBlank()) {
            return false;
        }
        org.jsoup.nodes.Document document = Jsoup.parseBodyFragment(html);
        return !document.text().isBlank() || !document.select("img, table").isEmpty();
    }

    public static String getKielistettyTeksti(LokalisoituTekstiDto lokalisoituTekstiDto, Kieli kieli) {
        if (lokalisoituTekstiDto == null || kieli == null || lokalisoituTekstiDto.getTekstit() == null) {
            return null;
        }

        if (lokalisoituTekstiDto.getTekstit().containsKey(kieli)) {
            return lokalisoituTekstiDto.getTekstit().get(kieli);
        }

        Optional<Kieli> vaihtoehtoinenKieli = Arrays.stream(Kieli.values())
                .filter(vaihtoehtoKieli -> lokalisoituTekstiDto.getTekstit().containsKey(vaihtoehtoKieli) && lokalisoituTekstiDto.getTekstit().get(vaihtoehtoKieli) != null).findFirst();
        return vaihtoehtoinenKieli.map(value -> "[" + lokalisoituTekstiDto.getTekstit().get(value) + "]").orElse(null);
    }

    public static void addList(DokumenttiBase docBase, Collection<LokalisoituTekstiDto> tekstit) {
        addStringList(docBase, tekstit.stream()
                .filter(Objects::nonNull)
                .map(kuvaus -> getTextString(docBase, kuvaus))
                .collect(Collectors.toList()));
    }

    public static void addStringList(DokumenttiBase docBase, Collection<String> tekstit) {
        Element ul = docBase.getDocument().createElement("ul");
        tekstit.stream()
                .filter(str -> !StringUtils.isEmpty(str))
                .forEach(str -> {
                    Element li = docBase.getDocument().createElement("li");
                    Node imported = importHtmlFragment(docBase.getDocument(), str);
                    if (imported != null) {
                        li.appendChild(imported);
                    }
                    ul.appendChild(li);
                });
        docBase.getBodyElement().appendChild(ul);
    }

    public static void addPlaceholder(DokumenttiBase docBase) {
        docBase.getBodyElement().appendChild(docBase.getDocument().createElement("br"));
    }

    private static String removeInternalLink(String text) {
        org.jsoup.nodes.Document stringRoutenodeCleaned = Jsoup.parse(text, "", Parser.xmlParser());
        stringRoutenodeCleaned.select("a[routenode]").forEach(org.jsoup.nodes.Node::unwrap);
        return stringRoutenodeCleaned.toString();
    }

    public static String stripNonValidXMLCharacters(String in) {
        StringBuilder out = new StringBuilder();
        char current;

        if (in == null || ("".equals(in))) return "";
        for (int i = 0; i < in.length(); i++) {
            current = in.charAt(i);
            if (current == 0x9
                    || current == 0xA
                    || current == 0xD
                    || current >= 0x20 && current <= 0xD7FF
                    || current >= 0xE000 && current <= 0xFFFD) {
                out.append(current);
            }
        }

        return out.toString();
    }

    public static Element newBoldElement(Document doc, String teksti) {
        Element strong = doc.createElement("strong");
        strong.appendChild(doc.createTextNode(teksti));
        return strong;
    }

    public static Element newItalicElement(DokumenttiBase docBase, String teksti) {
        Element emphasis = docBase.getDocument().createElement("em");

        Node imported = importHtmlFragment(docBase.getDocument(), cleanHtml(teksti));
        if (imported != null) {
            emphasis.appendChild(imported);
        }
        return emphasis;
    }

    /**
     * Palauttaa laajuuden muodossa "minimi - laajuus", tai pelkän toisen arvon jos vain toinen on annettu.
     * Nolla on validi laajuus, null-arvot ohitetaan. Palauttaa null, jos kumpaakaan ei ole annettu.
     */
    public static String laajuusVali(Number minimiLaajuus, Number laajuus) {
        String vali = Stream.of(minimiLaajuus, laajuus)
                .filter(Objects::nonNull)
                .map(String::valueOf)
                .collect(Collectors.joining(" - "));
        return vali.isEmpty() ? null : vali;
    }

    public static String selectLaajuusYksikkoMessage(LaajuusYksikko laajuusYksikko) {
        if (laajuusYksikko == null) {
            return "docgen.laajuus.op";
        }
        switch (laajuusYksikko) {
            case OPINTOVIIKKO:
                return "docgen.laajuus.ov";
            case OPINTOPISTE:
                return "docgen.laajuus.op";
            case OSAAMISPISTE:
                return "docgen.laajuus.osp";
            case KURSSI:
                return "docgen.laajuus.kurssi";
            case TUNTI:
                return "docgen.laajuus.tunti";
            case VIIKKO:
                return "docgen.laajuus.viikkoa";
            case VUOSIVIIKKOTUNTI:
                return "docgen.laajuus.vuosiviikkotunti";
            case VUOSI:
                return "docgen.laajuus.vuosi";
            default:
                return "docgen.laajuus.op"; // palautetaan 'op', joka oli default ennen laajuusyksikön tuloa
        }
    }

    public static void addTekstiosa(DokumenttiBase docBase, LokalisoituTekstiDto pohjanTekstiosa, TekstiosaDto tekstiosa, String tagi) {
        if (tekstiosa != null) {
            LokalisoituTekstiDto otsikko = tekstiosa.getOtsikko();
            LokalisoituTekstiDto teksti = tekstiosa.getTeksti();
            if (otsikko != null) {
                addLokalisoituteksti(docBase, otsikko, tagi);
            }

            if (pohjanTekstiosa != null) {
                addLokalisoituteksti(docBase, pohjanTekstiosa, tagi);
            }

            if (teksti != null) {
                addLokalisoituteksti(docBase, teksti, tagi);
            }
        }
    }

    public static void addTekstiosa(DokumenttiBase docBase, TekstiosaDto tekstiosa, String tagi) {
        if (tekstiosa != null) {
            LokalisoituTekstiDto otsikko = tekstiosa.getOtsikko();
            LokalisoituTekstiDto teksti = tekstiosa.getTeksti();
            if (otsikko != null) {
                addLokalisoituteksti(docBase, otsikko, tagi);
            }
            if (teksti != null) {
                addLokalisoituteksti(docBase, teksti, tagi);
            }
        }
    }

    public static String cleanHtml(String string) {
        if (string == null) {
            return "";
        }
        String cleanXmlString = Jsoup.clean(stripNonValidXMLCharacters(string), ValidHtml.WhitelistType.NORMAL_PDF.getWhitelist());
        cleanXmlString = removeInternalLink(cleanXmlString);
        cleanXmlString = stripImgAltAttributes(cleanXmlString);
        String out = StringEscapeUtils.unescapeHtml4(cleanXmlString);
        return PdfTextSanitizer.applyCharacterReplacements(out);
    }

    private static String stripImgAltAttributes(String html) {
        org.jsoup.nodes.Document doc = Jsoup.parseBodyFragment(html);
        doc.select("img[alt]").forEach(img -> img.removeAttr("alt"));
        return doc.body().html();
    }

    public static void sanitizeDocumentLinks(Document doc) {
        if (doc == null) {
            return;
        }
        NodeList links = doc.getElementsByTagName("a");
        for (int i = 0; i < links.getLength(); i++) {
            Element a = (Element) links.item(i);
            if (!a.hasAttribute("href")) {
                continue;
            }
            String href = a.getAttribute("href").trim();
            if (!isHttpUrl(href)) {
                continue;
            }
            if (isValidHttpUrl(href)) {
                a.setAttribute("href", href);
            } else {
                a.removeAttribute("href");
            }
        }
    }

    static boolean isValidHttpUrl(String href) {
        if (href == null || href.isBlank()) {
            return false;
        }
        try {
            URI uri = new URI(href.trim());
            String scheme = uri.getScheme();
            return ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    && uri.getHost() != null && !uri.getHost().isBlank();
        } catch (URISyntaxException e) {
            return false;
        }
    }

    private static boolean isHttpUrl(String href) {
        return href.regionMatches(true, 0, "http://", 0, 7)
                || href.regionMatches(true, 0, "https://", 0, 8);
    }

    public static Element getList(DokumenttiBase docBase, Collection<LokalisoituTekstiDto> tekstit) {
        return getStringList(docBase, tekstit.stream()
                .filter(Objects::nonNull)
                .map(kuvaus -> getTextString(docBase, kuvaus))
                .collect(Collectors.toList()));
    }

    public static void addTavoitelista(DokumenttiBase docBase, List<LokalisoituTekstiDto> tavoitteet) {
        Element ul = docBase.getDocument().createElement("ul");
        if (tavoitteet != null) {
            tavoitteet.forEach(tavoite -> {
                Element li = docBase.getDocument().createElement("li");
                li.setTextContent(getTextString(docBase, tavoite));
                ul.appendChild(li);
            });
        }
        docBase.getBodyElement().appendChild(ul);
    }

    public static void addTavoiteryhmat(DokumenttiBase docBase, List<KoulutuksenOsaTavoiteRyhmaDto> tavoiteryhmat) {
        if (tavoiteryhmat == null) {
            return;
        }
        tavoiteryhmat.forEach(ryhma -> {
            String otsikko = getTextString(docBase, ryhma.getOtsikko());
            if (!StringUtils.isEmpty(otsikko)) {
                addTeksti(docBase, otsikko, "h6");
            }
            addTavoitelista(docBase, ryhma.getTavoitteet());
        });
    }

    public static Element getStringList(DokumenttiBase docBase, Collection<String> tekstit) {
        Element ul = docBase.getDocument().createElement("ul");
        tekstit.stream()
                .filter(str -> !StringUtils.isEmpty(str))
                .forEach(str -> {
                    Element li = docBase.getDocument().createElement("li");
                    Node imported = importHtmlFragment(docBase.getDocument(), str);
                    if (imported != null) {
                        li.appendChild(imported);
                    }
                    ul.appendChild(li);
                });
        return ul;
    }

    public static Element createSpacer(DokumenttiBase docBase, String marginBottom) {
        Element spacer = docBase.getDocument().createElement("div");
        spacer.setAttribute("style", "margin-bottom: " + marginBottom + ";");
        return spacer;
    }

    public static Element createSpacer(DokumenttiBase docBase) {
        return createSpacer(docBase, "20px");
    }

}
