package com.drivewise.config;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Writes a small sample study handbook as a PDF so the AI Study Assistant has material to search on first start.
 * It is general road-safety guidance written for the demo, not official Department of Transport Management material.
 * Page numbers matter: the demo evaluation questions point at them.
 */
final class DemoHandbook {

    static final String TITLE = "Driving Theory Handbook (Sample)";

    record Page(String heading, List<String> paragraphs) {
    }

    static final List<Page> PAGES = List.of(
            new Page("About this handbook", List.of(
                    "This sample handbook was written for the DriveWise AI demonstration. It summarises general road "
                            + "safety guidance that learner drivers study before the written (theory) driving licence "
                            + "test. It is not official material from the Department of Transport Management. Always "
                            + "check the latest official rules before your examination.",
                    "The theory test checks that a learner understands traffic rules, road signs, safe driving "
                            + "habits, basic vehicle knowledge, first aid and responsible behaviour on the road. Each "
                            + "page of this handbook covers one of these topics.",
                    "Students can ask the DriveWise AI Study Assistant questions about this handbook. The assistant "
                            + "searches these pages and shows the page number its answer came from.")),
            new Page("Road signs: shapes and colours", List.of(
                    "Road signs are grouped by shape and colour so that drivers can understand them quickly, even "
                            + "from a distance.",
                    "Warning signs are triangles with a red border. They warn of a hazard ahead, such as a sharp "
                            + "bend, a school, a pedestrian crossing, a narrow bridge or falling rocks. When you see a "
                            + "warning sign, slow down and be ready to stop.",
                    "Prohibitory signs are circles with a red border. They tell you what you must not do, for "
                            + "example no entry, no overtaking, no parking, no U-turn or a maximum speed limit.",
                    "Mandatory signs are blue circles. They tell you what you must do, such as turn left only, keep "
                            + "left or the minimum speed.",
                    "The STOP sign is a red octagon with eight sides. You must stop completely at the line and go "
                            + "only when the road is clear. The GIVE WAY sign is an upside-down triangle: slow down and "
                            + "let traffic on the main road pass first.",
                    "Information signs are usually blue rectangles. They show parking places, hospitals, petrol "
                            + "pumps and directions.")),
            new Page("Traffic signals and road markings", List.of(
                    "A red traffic light means stop and wait behind the stop line. An amber (yellow) light means stop "
                            + "unless you are so close to the line that stopping would be unsafe. A green light means "
                            + "you may go if the junction is clear.",
                    "A flashing amber light means proceed with great care and give way to pedestrians. When a traffic "
                            + "police officer is directing traffic, the officer's hand signals must be followed even if "
                            + "they differ from the traffic lights.",
                    "A solid (continuous) line in the centre of the road means you must not cross it or overtake. A "
                            + "broken line means you may cross it to overtake when it is safe. Two solid lines mean no "
                            + "crossing from either side.",
                    "A zebra crossing is marked with wide black and white stripes. Drivers must slow down and give "
                            + "way to pedestrians who are on or about to step onto the crossing. Never overtake another "
                            + "vehicle near a zebra crossing.")),
            new Page("Keeping left, lanes and overtaking", List.of(
                    "In Nepal, vehicles drive on the left side of the road. Keep to the left of the road unless you "
                            + "are overtaking or turning right. Slow vehicles should use the left lane.",
                    "Overtake only on the right side of the vehicle in front. Before overtaking, check your mirrors, "
                            + "give a signal, make sure the road ahead is clear and that nobody is overtaking you.",
                    "Never overtake on a bend, at the top of a hill, on a bridge, at a junction, at a pedestrian "
                            + "crossing, or where a solid centre line or a no-overtaking sign is present.",
                    "When another vehicle is overtaking you, keep left, do not speed up, and let it pass safely.",
                    "Use your indicator lights before changing lane, turning or pulling away from the kerb, and "
                            + "switch them off after the manoeuvre so other road users are not confused.")),
            new Page("Junctions, roundabouts and right of way", List.of(
                    "At a junction without signals or signs, slow down, look both ways and give way to traffic that "
                            + "is already on the main road. Do not enter a junction unless your exit is clear.",
                    "At a roundabout, give way to vehicles coming from your right, which are already on the "
                            + "roundabout. Because traffic keeps left, vehicles move around the roundabout in a "
                            + "clockwise direction. Signal left before you take your exit.",
                    "Always give way to ambulances, fire engines and police vehicles that are using sirens or "
                            + "flashing lights. Move to the left and stop if necessary so they can pass.",
                    "On narrow mountain roads, the vehicle going downhill should give way to the vehicle coming "
                            + "uphill, because it is harder for an uphill vehicle to stop and start again.")),
            new Page("Speed, following distance and bad weather", List.of(
                    "Always obey the posted speed limit, and drive slower than the limit when the road, traffic or "
                            + "weather make it unsafe. Near schools, hospitals and markets, drive slowly and watch for "
                            + "people crossing.",
                    "Keep a safe following distance using the two-second rule: when the vehicle in front passes a "
                            + "fixed point, you should reach the same point at least two seconds later. In rain or on a "
                            + "wet road, double the gap to at least four seconds.",
                    "Stopping distance grows quickly with speed. It is the thinking distance (the time it takes to "
                            + "react) plus the braking distance. Doubling your speed makes the braking distance about "
                            + "four times longer.",
                    "In fog, use low-beam headlights or fog lights, not high beam, because high beam reflects off the "
                            + "fog and reduces what you can see. In heavy rain, slow down to avoid skidding and "
                            + "aquaplaning.")),
            new Page("Alcohol, phones, helmets and seat belts", List.of(
                    "Driving after drinking alcohol is prohibited. Alcohol slows reaction time, affects judgement and "
                            + "makes crashes far more likely. Traffic police carry out breath tests, and drivers who are "
                            + "caught face fines and licence penalties.",
                    "Do not use a mobile phone while driving or riding. Talking, texting or looking at a phone takes "
                            + "your attention away from the road. If you must use the phone, stop in a safe place first.",
                    "Motorcycle and scooter riders and their pillion passengers must wear a properly fastened helmet "
                            + "on every journey. A helmet greatly reduces the risk of serious head injury.",
                    "Drivers and passengers in cars should wear seat belts. Children should travel in the back seat.",
                    "Do not drive when you are very tired or taking medicine that causes drowsiness.")),
            new Page("Vehicle controls and daily checks", List.of(
                    "Before driving, carry out simple checks: tyres (pressure and tread), lights and indicators, "
                            + "brakes, horn, mirrors, and fuel. A worn tyre has poor grip, especially on wet roads.",
                    "Check the engine oil level with the dipstick when the engine is cold and the vehicle is on level "
                            + "ground. Low oil can damage the engine. Also check the coolant level and the brake fluid.",
                    "The clutch disconnects the engine from the wheels so that you can change gear smoothly and stop "
                            + "without stalling. The accelerator controls engine speed, and the brake slows the vehicle.",
                    "If a red warning light appears on the dashboard, such as the oil pressure or engine temperature "
                            + "warning, stop safely as soon as possible and switch off the engine to prevent damage.",
                    "Never pour cold water on an overheated engine and never open a hot radiator cap.")),
            new Page("Documents you must carry", List.of(
                    "When driving, carry your valid driving licence for the category of vehicle you are driving. A "
                            + "learner must not drive alone without meeting the rules for learners.",
                    "Carry the vehicle's registration certificate, commonly called the bluebook, which shows that "
                            + "the vehicle is registered and its tax is paid.",
                    "Carry a valid insurance certificate. Third-party insurance protects other people who may be "
                            + "injured or whose property may be damaged by your vehicle.",
                    "Vehicles must pass the pollution (emission) test, and the valid pollution test sticker should be "
                            + "displayed on the vehicle.",
                    "Traffic police may ask to see these documents at any time. Driving without them can lead to a "
                            + "fine.")),
            new Page("First aid and what to do after an accident", List.of(
                    "If you are involved in or see an accident, stop safely and switch on your hazard warning lights. "
                            + "Place a warning triangle behind the vehicles to warn approaching traffic.",
                    "Call for help. In Nepal, the police emergency number is 100, the fire service is 101, the "
                            + "ambulance service is 102 and the traffic police is 103.",
                    "Do not move an injured person unless they are in danger, for example from fire or traffic, "
                            + "because moving them can make a spinal injury worse.",
                    "Check that the injured person is breathing. Stop heavy bleeding by pressing firmly on the wound "
                            + "with a clean cloth. Keep the person warm and calm until help arrives.",
                    "Do not give an injured person anything to eat or drink. Give the police your details and stay "
                            + "at the scene until you are allowed to leave.")),
            new Page("Environment, noise and road courtesy", List.of(
                    "Use the horn only when it is needed to warn others of danger. In the Kathmandu Valley, "
                            + "unnecessary use of the horn is banned, and drivers can be fined for it.",
                    "Switch off the engine when you are parked or waiting for a long time. Idling wastes fuel and "
                            + "pollutes the air. Keep your vehicle well maintained so that it does not give out black "
                            + "smoke.",
                    "Be patient and courteous. Give way to pedestrians, especially children, the elderly and people "
                            + "with disabilities. Do not splash pedestrians when driving through puddles.",
                    "Park only in permitted places, never on a footpath, at a bus stop, near a junction or in front "
                            + "of a gate. Wrong parking blocks traffic and puts pedestrians in danger.",
                    "Never throw rubbish from a vehicle. Keep the road clean for everyone.")));

    private static final float MARGIN = 60;
    private static final float BODY_SIZE = 11;
    private static final float LEADING = 15.5f;

    private DemoHandbook() {
    }

    static void write(Path out) throws IOException {
        PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        try (PDDocument doc = new PDDocument()) {
            for (int i = 0; i < PAGES.size(); i++) {
                Page content = PAGES.get(i);
                PDPage page = new PDPage(PDRectangle.A4);
                doc.addPage(page);
                float width = page.getMediaBox().getWidth() - 2 * MARGIN;
                float y = page.getMediaBox().getHeight() - MARGIN;
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    y = line(cs, regular, 9, MARGIN, y, TITLE.toUpperCase()) - 16;
                    y = line(cs, bold, 18, MARGIN, y, content.heading()) - 14;
                    for (String paragraph : content.paragraphs()) {
                        for (String text : wrap(paragraph, regular, BODY_SIZE, width)) {
                            y = line(cs, regular, BODY_SIZE, MARGIN, y, text);
                        }
                        y -= 8;
                    }
                    line(cs, regular, 9, MARGIN, 40, "DriveWise AI sample study material - page " + (i + 1));
                }
            }
            doc.save(out.toFile());
        }
    }

    private static float line(PDPageContentStream cs, PDType1Font font, float size, float x, float y, String text)
            throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(text);
        cs.endText();
        return y - Math.max(LEADING, size * 1.35f);
    }

    private static List<String> wrap(String text, PDType1Font font, float size, float width) throws IOException {
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (font.getStringWidth(candidate) / 1000 * size > width && !current.isEmpty()) {
                lines.add(current.toString());
                current = new StringBuilder(word);
            } else {
                current = new StringBuilder(candidate);
            }
        }
        if (!current.isEmpty()) {
            lines.add(current.toString());
        }
        return lines;
    }
}
