package pt.isel.sbd.nexum.io;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import pt.isel.sbd.nexum.dao.FichaDao.Ficha;

/**
 * Exportar / importar a ficha clínica em XML (4.4 / 4.5).
 *
 * Usa só o DOM do próprio JDK (javax.xml / org.w3c.dom), sem bibliotecas externas.
 * Os elementos têm os mesmos nomes que os campos do JSON (ver FichaMapa):
 *
 *   <ficha formato="nexumvitae.ficha" versao="1" exportado_em="2026-12-05T10:30:00">
 *     <utente><num_sns>100000001</num_sns><nome>...</nome>...</utente>
 *     <preferencias><preferencia>...</preferencia></preferencias>
 *     <antecedentes><antecedente><tipo>alergia</tipo>...</antecedente></antecedentes>
 *     <planos_vacinacao><plano>...</plano></planos_vacinacao>
 *     <atos><ato><id_ato>7</id_ato>...<prescricoes><prescricao>...</prescricao></prescricoes></ato></atos>
 *   </ficha>
 *
 * Os campos sem valor (null) não são escritos. O leitor está protegido contra XXE
 * (não aceita DOCTYPE nem entidades externas).
 *
 * Exemplo:
 *   String xml = FichaXml.escrever(new FichaDao().ficha(numSns));     // exportar
 *   FichaDao.Ficha f = FichaXml.ler(bytesDoFicheiro);                  // importar (valida)
 */
public final class FichaXml {

    private FichaXml() { }

    public static final String TIPO_MIME = "application/xml";
    private static final String RAIZ = "ficha";
    /** Campos do cabeçalho, escritos como atributos do elemento raiz. */
    private static final List<String> ATRIBUTOS = List.of("formato", "versao", "exportado_em");

    // ------------------------------------------------------------ escrita

    /** XML em UTF-8, indentado. */
    public static String escrever(Ficha f) {
        try {
            Document doc = construtor().newDocument();
            doc.setXmlStandalone(true);
            Element raiz = doc.createElement(RAIZ);
            doc.appendChild(raiz);
            Map<String, Object> m = FichaMapa.paraMapa(f);
            for (Map.Entry<String, Object> e : m.entrySet()) {
                if (ATRIBUTOS.contains(e.getKey())) raiz.setAttribute(e.getKey(), texto(e.getValue()));
                else acrescentar(doc, raiz, e.getKey(), e.getValue());
            }
            TransformerFactory tf = TransformerFactory.newInstance();
            tf.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            Transformer t = tf.newTransformer();
            t.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            t.setOutputProperty(OutputKeys.INDENT, "yes");
            t.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
            t.setOutputProperty(OutputKeys.STANDALONE, "yes");
            StringWriter w = new StringWriter();
            t.transform(new DOMSource(doc), new StreamResult(w));
            return w.toString();
        } catch (ParserConfigurationException | TransformerException e) {
            throw new IllegalStateException("Não foi possível gerar o XML", e);   // não acontece com o JDK
        }
    }

    private static void acrescentar(Document doc, Element pai, String nome, Object v) {
        if (v == null) return;
        Element el = doc.createElement(nome);
        pai.appendChild(el);
        if (v instanceof Map<?, ?> m) {
            for (Map.Entry<?, ?> e : m.entrySet()) acrescentar(doc, el, e.getKey().toString(), e.getValue());
        } else if (v instanceof List<?> l) {
            String item = FichaMapa.LISTAS.getOrDefault(nome, "item");
            for (Object o : l) acrescentar(doc, el, item, o);
        } else {
            el.setTextContent(texto(v));
        }
    }

    private static String texto(Object v) {
        return v instanceof BigDecimal b ? b.toPlainString() : String.valueOf(v);
    }

    // ------------------------------------------------------------ leitura

    /** Lê a partir dos bytes do ficheiro (respeita o encoding declarado no <?xml ...?>). */
    public static Ficha ler(byte[] xml) {
        if (xml == null || xml.length == 0) throw new IllegalArgumentException("O ficheiro está vazio.");
        Document doc;
        try {
            doc = construtor().parse(new ByteArrayInputStream(xml));
        } catch (SAXParseException e) {
            throw new IllegalArgumentException("XML inválido (linha " + e.getLineNumber() + ", coluna "
                    + e.getColumnNumber() + "): " + e.getMessage());
        } catch (SAXException | IOException | ParserConfigurationException e) {
            throw new IllegalArgumentException("XML inválido: " + e.getMessage());
        }
        Element raiz = doc.getDocumentElement();
        if (!RAIZ.equals(raiz.getTagName()))
            throw new IllegalArgumentException("O elemento raiz do XML tem de ser <" + RAIZ + ">.");
        Map<String, Object> m = new LinkedHashMap<>();
        NamedNodeMap at = raiz.getAttributes();
        for (int k = 0; k < at.getLength(); k++) {
            Attr a = (Attr) at.item(k);
            m.put(a.getName(), a.getValue());
        }
        for (Element filho : filhos(raiz)) {
            if (m.containsKey(filho.getTagName()))
                throw new IllegalArgumentException("Elemento repetido: <" + filho.getTagName() + ">.");
            m.put(filho.getTagName(), valor(filho));
        }
        return FichaMapa.deMapa(m);
    }

    public static Ficha ler(String xml) {
        return ler(xml == null ? null : xml.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Converte um elemento na árvore do FichaMapa:
     * listas (atos, prescricoes, ...) → List; elementos com filhos → Map; os restantes → texto.
     */
    private static Object valor(Element el) {
        List<Element> filhos = filhos(el);
        if (FichaMapa.LISTAS.containsKey(el.getTagName())) {
            List<Object> l = new ArrayList<>();
            for (Element f : filhos) l.add(valor(f));
            return l;
        }
        if (filhos.isEmpty()) return el.getTextContent();
        Map<String, Object> m = new LinkedHashMap<>();
        for (Element f : filhos) {
            if (m.containsKey(f.getTagName()))
                throw new IllegalArgumentException("Elemento repetido em <" + el.getTagName() + ">: <" + f.getTagName() + ">.");
            m.put(f.getTagName(), valor(f));
        }
        return m;
    }

    private static List<Element> filhos(Element el) {
        List<Element> l = new ArrayList<>();
        NodeList nl = el.getChildNodes();
        for (int k = 0; k < nl.getLength(); k++)
            if (nl.item(k).getNodeType() == Node.ELEMENT_NODE) l.add((Element) nl.item(k));
        return l;
    }

    /** Parser seguro: sem DOCTYPE, sem entidades externas, sem XInclude (proteção contra XXE). */
    private static DocumentBuilder construtor() throws ParserConfigurationException {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        f.setFeature("http://xml.org/sax/features/external-general-entities", false);
        f.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        f.setXIncludeAware(false);
        f.setExpandEntityReferences(false);
        f.setNamespaceAware(false);
        DocumentBuilder b = f.newDocumentBuilder();
        b.setErrorHandler(null);   // não escrever avisos na consola; os erros chegam como exceção
        return b;
    }
}
