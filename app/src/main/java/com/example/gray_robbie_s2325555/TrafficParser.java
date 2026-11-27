package com.example.gray_robbie_s2325555;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

public class TrafficParser {
    private static final String XSI_NS = "http://www.w3.org/2001/XMLSchema-instance";

    private TrafficParser() { }

    public static List<Situation> parse(String xml) throws XmlPullParserException, IOException {
        List<Situation> situations = new ArrayList<>();

        XmlPullParserFactory factory = XmlPullParserFactory.newInstance();
        factory.setNamespaceAware(true);
        XmlPullParser xpp = factory.newPullParser();
        xpp.setInput(new StringReader(xml));

        Situation current = null;
        boolean inComment = false, inTo = false, inFrom = false, inLocation = false;

        int eventType = xpp.getEventType();
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                String tag = xpp.getName();
                if (tag.equals("situationRecord")) {
                    current = new Situation();
                    String id = xpp.getAttributeValue(null, "id");
                    current.id = id == null ? "" : id;
                    String xsiType = xpp.getAttributeValue(XSI_NS, "type");
                    if (xsiType != null) current.type = xsiType;
                } else if (current != null) {
                    if (tag.equals("generalPublicComment")) inComment = true;
                    else if (tag.equals("groupOfLocations")) inLocation = true;
                    else if (tag.equals("to")) inTo = true;
                    else if (tag.equals("from")) inFrom = true;
                    else if (tag.equals("value") && inComment && current.comment.isEmpty()) current.comment = clean(xpp.nextText());
                    else if (tag.equals("value") && inLocation) addLocation(current, clean(xpp.nextText()));
                    else if (tag.equals("overallStartTime")) current.startTime = clean(xpp.nextText());
                    else if (tag.equals("overallEndTime")) current.endTime = clean(xpp.nextText());
                    else if (tag.equals("delaysType")) current.delays = clean(xpp.nextText());
                    else if (tag.equals("tpegDirection")) current.direction = clean(xpp.nextText());
                    else if (tag.equals("numberOfOperationalLanes")) current.lanesOpen = clean(xpp.nextText());
                    else if (tag.equals("numberOfLanesRestricted")) current.lanesRestricted = clean(xpp.nextText());
                    else if (tag.equals("probabilityOfOccurrence")) current.probability = clean(xpp.nextText());
                    else if (tag.equals("situationRecordVersionTime")) current.updated = clean(xpp.nextText());
                    else if (tag.endsWith("ManagementType")) current.type = clean(xpp.nextText());
                    else if (tag.equals("latitude")) {
                        double v = toDouble(xpp.nextText());
                        if (inFrom) current.fromLat = v; else if (inTo) current.toLat = v;
                    } else if (tag.equals("longitude")) {
                        double v = toDouble(xpp.nextText());
                        if (inFrom) current.fromLon = v; else if (inTo) current.toLon = v;
                    }
                }
            } else if (eventType == XmlPullParser.END_TAG) {
                String tag = xpp.getName();
                if (tag.equals("generalPublicComment")) inComment = false;
                else if (tag.equals("groupOfLocations")) inLocation = false;
                else if (tag.equals("to")) inTo = false;
                else if (tag.equals("from")) inFrom = false;
                else if (tag.equals("situationRecord") && current != null) {
                    situations.add(current);
                    current = null;
                }
            }
            eventType = xpp.next();
        }
        return situations;
    }

    private static void addLocation(Situation s, String text) {
        String v = text == null ? "" : text.trim();
        if (v.isEmpty() || v.equals(s.road)) return;
        if (s.road.isEmpty() && v.matches("[AMB]\\d+(\\(M\\))?")) {
            s.road = v;
        } else if (!s.location.contains(v)) {
            s.location += (s.location.isEmpty() ? "" : "; ") + v;
        }
    }

    private static String clean(String s) {
        return s == null ? "" : s.replaceAll("\\s+", " ").trim();
    }

    private static double toDouble(String s) {
        try {
            return Double.parseDouble(s.trim());
        } catch (Exception e) {
            return 0;
        }
    }
}