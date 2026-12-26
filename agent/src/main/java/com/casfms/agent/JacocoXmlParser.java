package com.casfms.agent;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;

import com.casfms.agent.Coverage.BranchGap;
import com.casfms.agent.Coverage.ClassCoverage;
import com.casfms.agent.Coverage.Counts;

/** jacoco.xml → {@link Coverage}. */
public final class JacocoXmlParser {

    private JacocoXmlParser() {
    }

    public static Coverage parse(InputStream xml) throws IOException {
        Element report = readXml(xml);
        Map<String, Counts> packages = new LinkedHashMap<>();
        Map<String, ClassCoverage> classes = new LinkedHashMap<>();
        for (Element pkg : children(report, "package")) {
            String packageName = pkg.getAttribute("name").replace('/', '.');
            packages.put(packageName, counts(pkg));
            for (Element source : children(pkg, "sourcefile")) {
                ClassCoverage coverage = classCoverage(packageName, source);
                classes.put(coverage.fullName(), coverage);
            }
        }
        return new Coverage(counts(report), packages, classes);
    }

    private static ClassCoverage classCoverage(String packageName, Element source) {
        List<Integer> uncoveredLines = new ArrayList<>();
        List<BranchGap> branchGaps = new ArrayList<>();
        for (Element line : children(source, "line")) {
            int number = number(line, "nr");
            // mi/ci: kaçırılan/kapsanan komut, mb/cb: kaçırılan/kapsanan dal
            if (number(line, "ci") == 0 && number(line, "mi") > 0) {
                uncoveredLines.add(number);
            }
            int missedBranches = number(line, "mb");
            if (missedBranches > 0) {
                branchGaps.add(new BranchGap(number, missedBranches, missedBranches + number(line, "cb")));
            }
        }
        String simpleName = source.getAttribute("name").replaceFirst("\\.java$", "");
        return new ClassCoverage(packageName, simpleName, counts(source), uncoveredLines, branchGaps);
    }

    /** Yalnızca öğenin kendi sayaçları; alt öğelerinkiler sayılmaz. */
    private static Counts counts(Element element) {
        int[] line = {0, 0};
        int[] branch = {0, 0};
        for (Element counter : children(element, "counter")) {
            int[] target = switch (counter.getAttribute("type")) {
                case "LINE" -> line;
                case "BRANCH" -> branch;
                default -> new int[2];
            };
            target[0] = number(counter, "missed");
            target[1] = number(counter, "covered");
        }
        return new Counts(line[0], line[1], branch[0], branch[1]);
    }

    /** Dış DTD ve dış varlıklar yüklenmez (rapor, yanında bulunmayan report.dtd'ye başvurur). */
    static Element readXml(InputStream xml) throws IOException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setExpandEntityReferences(false);
            return factory.newDocumentBuilder().parse(xml).getDocumentElement();
        } catch (ParserConfigurationException | SAXException ex) {
            throw new IOException("XML okunamadı: " + ex.getMessage(), ex);
        }
    }

    static List<Element> children(Element parent, String name) {
        List<Element> result = new ArrayList<>();
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && element.getTagName().equals(name)) {
                result.add(element);
            }
        }
        return result;
    }

    static int number(Element element, String attribute) {
        String value = element.getAttribute(attribute);
        return value.isEmpty() ? 0 : Integer.parseInt(value);
    }
}
