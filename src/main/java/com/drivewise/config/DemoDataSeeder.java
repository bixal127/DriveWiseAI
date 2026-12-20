package com.drivewise.config;

import com.drivewise.domain.AttemptAnswer;
import com.drivewise.domain.Course;
import com.drivewise.domain.Enrollment;
import com.drivewise.domain.EvalCase;
import com.drivewise.domain.LicenseCategory;
import com.drivewise.domain.MockTest;
import com.drivewise.domain.PracticalSession;
import com.drivewise.domain.Question;
import com.drivewise.domain.Role;
import com.drivewise.domain.StudyDocument;
import com.drivewise.domain.TestAttempt;
import com.drivewise.domain.Topic;
import com.drivewise.domain.User;
import com.drivewise.rag.DocumentService;
import com.drivewise.repository.CourseRepository;
import com.drivewise.repository.EnrollmentRepository;
import com.drivewise.repository.EvalCaseRepository;
import com.drivewise.repository.MockTestRepository;
import com.drivewise.repository.PracticalSessionRepository;
import com.drivewise.repository.QuestionRepository;
import com.drivewise.repository.StudyDocumentRepository;
import com.drivewise.repository.TestAttemptRepository;
import com.drivewise.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/** Fills an empty database with demo users, courses, study material, questions, tests and results. */
@Component
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final boolean enabled;
    private final UserRepository users;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final PracticalSessionRepository sessions;
    private final QuestionRepository questions;
    private final MockTestRepository tests;
    private final TestAttemptRepository attempts;
    private final EvalCaseRepository evalCases;
    private final DocumentService documents;
    private final StudyDocumentRepository studyDocuments;
    private final PasswordEncoder encoder;
    private final Clock clock;

    public DemoDataSeeder(@Value("${app.seed-demo-data:true}") boolean enabled, UserRepository users,
                          CourseRepository courses, EnrollmentRepository enrollments,
                          PracticalSessionRepository sessions, QuestionRepository questions, MockTestRepository tests,
                          TestAttemptRepository attempts, EvalCaseRepository evalCases, DocumentService documents,
                          StudyDocumentRepository studyDocuments, PasswordEncoder encoder, Clock clock) {
        this.enabled = enabled;
        this.users = users;
        this.courses = courses;
        this.enrollments = enrollments;
        this.sessions = sessions;
        this.questions = questions;
        this.tests = tests;
        this.attempts = attempts;
        this.evalCases = evalCases;
        this.documents = documents;
        this.studyDocuments = studyDocuments;
        this.encoder = encoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) throws IOException {
        try {
            restoreHandbookFile();
        } catch (IOException | RuntimeException e) {
            log.warn("Could not restore the demo handbook PDF: {}", e.getMessage());
        }
        if (!enabled || users.count() > 0) {
            return;
        }
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = now.toLocalDate();

        // ---------- Users ----------
        User admin = user("Admin", "admin@drivewise.local", "System Administrator", "Admin123", Role.ADMIN);
        User ramesh = user("Instructor", "ramesh@drivewise.local", "Ramesh Shrestha", "Instructor123", Role.INSTRUCTOR);
        User sita = user("sita", "sita@drivewise.local", "Sita Gurung", "Instructor123", Role.INSTRUCTOR);
        User aarav = user("Student", "aarav@drivewise.local", "Aarav Sharma", "Student123", Role.STUDENT);
        User anisha = user("anisha", "anisha@drivewise.local", "Anisha Thapa", "Student123", Role.STUDENT);
        User bikash = user("bikash", "bikash@drivewise.local", "Bikash Rai", "Student123", Role.STUDENT);
        User sujata = user("sujata", "sujata@drivewise.local", "Sujata Karki", "Student123", Role.STUDENT);
        User nabin = user("nabin", "nabin@drivewise.local", "Nabin Adhikari", "Student123", Role.STUDENT);
        User pooja = user("pooja", "pooja@drivewise.local", "Pooja Magar", "Student123", Role.STUDENT);
        User rohan = user("rohan", "rohan@drivewise.local", "Rohan Basnet", "Student123", Role.STUDENT);

        // ---------- Courses ----------
        Course bike = course("Motorcycle & Scooter Licence", LicenseCategory.A, 30, 15, 8000,
                "Learn to ride a motorcycle or scooter safely: balance, gear changes, braking, the figure-of-eight "
                        + "trial and riding in city traffic. Includes theory preparation for the written test.",
                ramesh, sita);
        Course car = course("Car Driving Course", LicenseCategory.B, 45, 20, 18000,
                "From your first time behind the wheel to confident driving on Kathmandu roads: clutch control, "
                        + "parking, reversing, hill starts and highway driving, plus full theory preparation.",
                ramesh);
        Course scooter = course("Scooter Basics", LicenseCategory.K, 20, 10, 6000,
                "A short course for automatic scooters and mopeds, ideal for first-time riders.", sita);

        // ---------- Enrolments + practical sessions ----------
        Enrollment eAarav = enroll(aarav, car, ramesh, now.minusDays(20));
        Enrollment eAnisha = enroll(anisha, bike, sita, now.minusDays(15));
        Enrollment eBikash = enroll(bikash, bike, ramesh, now.minusDays(12));
        Enrollment eSujata = enroll(sujata, scooter, sita, now.minusDays(6));
        enroll(nabin, car, ramesh, now.minusDays(3));
        enroll(pooja, bike, null, now.minusDays(1));
        enroll(rohan, scooter, sita, now.minusDays(60)).complete(now.minusDays(30));

        session(eAarav, today.minusDays(10).atTime(7, 0), "Completed", 5,
                "First lesson. Good mirror checks, but stalls the engine on clutch release. Practise the biting point.");
        session(eAarav, today.minusDays(8).atTime(7, 0), "Completed", 6,
                "Smoother clutch control. Needs to signal earlier before turning.");
        session(eAarav, today.minusDays(6).atTime(7, 0), "Completed", 7, "Confident in light traffic. Parallel parking next.");
        session(eAarav, today.minusDays(4).atTime(7, 0), "Absent", null, "Did not attend; no message received.");
        session(eAarav, today.minusDays(2).atTime(7, 0), "Completed", 7,
                "Parallel parking improving. Remember to check blind spot when pulling out.");
        session(eAarav, today.plusDays(1).atTime(7, 0), null, null, null);
        session(eAarav, today.plusDays(3).atTime(7, 0), null, null, null);
        session(eAnisha, today.minusDays(5).atTime(8, 0), "Completed", 8, "Excellent balance on the figure-of-eight.");
        session(eAnisha, today.minusDays(3).atTime(8, 0), "Completed", 8, "Ready for city riding.");
        session(eAnisha, today.plusDays(2).atTime(8, 0), null, null, null);
        session(eBikash, today.minusDays(2).atTime(9, 0), "Completed", 6, "Brakes too late; practise gradual braking.");
        session(eBikash, today.plusDays(1).atTime(9, 0), null, null, null);
        session(eSujata, today.plusDays(2).atTime(10, 0), null, null, null);

        // ---------- Study material (indexed for the AI Study Assistant) ----------
        Path pdf = Files.createTempFile("drivewise-handbook", ".pdf");
        try {
            DemoHandbook.write(pdf);
            StudyDocument handbook = documents.importFile(pdf, DemoHandbook.TITLE,
                    "Sample handbook covering road signs, traffic rules, safe driving, vehicle checks, documents, "
                            + "first aid and road courtesy.", ramesh);
            seedEvaluation(handbook, now);
        } finally {
            Files.deleteIfExists(pdf);
        }

        // ---------- Question bank + mock tests ----------
        List<Question> q = seedQuestions(ramesh);
        MockTest mock1 = test("Theory Mock Test 1", "A mixed practice test covering every topic of the written exam.",
                15, 60, ramesh, q, 0, 5, 11, 17, 22, 1, 6, 12, 18, 27, 2, 7, 15, 24, 30);
        mock1.setPublished(true);
        MockTest quiz = test("Road Signs & Rules Quiz", "Quick revision of sign shapes, signals and right of way.",
                10, 50, sita, q, 0, 1, 2, 3, 4, 8, 9, 10);
        quiz.setPublished(true);
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < q.size(); i++) {
            all.add(i);
        }
        test("Full Practice Exam", "Every question in the bank. Still being reviewed, so not published yet.",
                30, 60, ramesh, q, all.stream().mapToInt(Integer::intValue).toArray());

        // ---------- Past results (so reports have data) ----------
        Random random = new Random(42);
        Map<Topic, Double> weakMechanics = Map.of(Topic.VEHICLE_MECHANICS, 0.25, Topic.FIRST_AID, 0.5);
        attempt(mock1, aarav, now.minusDays(8), 0.55, weakMechanics, random);
        attempt(mock1, aarav, now.minusDays(3), 0.8, Map.of(Topic.VEHICLE_MECHANICS, 0.4), random);
        attempt(quiz, aarav, now.minusDays(2), 0.85, Map.of(), random);
        attempt(mock1, anisha, now.minusDays(4), 0.9, Map.of(), random);
        attempt(quiz, anisha, now.minusDays(4), 0.95, Map.of(), random);
        attempt(mock1, bikash, now.minusDays(5), 0.45, Map.of(Topic.ROAD_SIGNS, 0.3), random);
        attempt(quiz, bikash, now.minusDays(1), 0.55, Map.of(Topic.ROAD_SIGNS, 0.4), random);
        attempt(mock1, sujata, now.minusDays(2), 0.7, Map.of(Topic.ENVIRONMENT, 0.4), random);
        attempt(mock1, nabin, now.minusDays(1), 0.6, weakMechanics, random);

        log.info("Demo data ready. Sign in as Admin / Admin123, Instructor / Instructor123 or Student / Student123");
    }

    private User user(String username, String email, String name, String password, Role role) {
        return users.save(new User(username, email, name, encoder.encode(password), role));
    }

    private Course course(String name, LicenseCategory category, int days, int sessionsIncluded, int fee,
                          String description, User... instructors) {
        Course c = new Course(name, description, category, days, sessionsIncluded, BigDecimal.valueOf(fee));
        c.getInstructors().addAll(List.of(instructors));
        return courses.save(c);
    }

    private Enrollment enroll(User student, Course course, User instructor, LocalDateTime when) {
        Enrollment e = new Enrollment(student, course, when);
        e.setInstructor(instructor);
        return enrollments.save(e);
    }

    private void session(Enrollment e, LocalDateTime start, String result, Integer score, String remarks) {
        PracticalSession s = new PracticalSession(e, e.getInstructor(), start, start.plusHours(1),
                e.getCourse().getLicenseCategory() == LicenseCategory.B ? "Suzuki Alto (training car)" : "Honda Dio (training scooter)",
                "Training ground, Kathmandu", start.minusDays(3));
        if (result != null) {
            s.recordAttendance("Completed".equals(result), score, remarks);
        }
        sessions.save(s);
    }

    private MockTest test(String title, String description, int minutes, int pass, User author, List<Question> bank,
                          int... indexes) {
        MockTest t = new MockTest(title, description, minutes, pass, author);
        List<Question> chosen = new ArrayList<>();
        for (int i : indexes) {
            chosen.add(bank.get(i));
        }
        t.replaceQuestions(chosen);
        return tests.save(t);
    }

    /** A submitted attempt where each answer is correct with the given probability (lower for weak topics). */
    private void attempt(MockTest test, User student, LocalDateTime start, double skill, Map<Topic, Double> weak,
                         Random random) {
        TestAttempt a = new TestAttempt(test, student, start);
        List<AttemptAnswer> answers = new ArrayList<>();
        for (Question question : test.getQuestions()) {
            double p = weak.getOrDefault(question.getTopic(), skill);
            String choice;
            if (random.nextDouble() < p) {
                choice = question.getCorrectOption();
            } else {
                List<String> wrong = new ArrayList<>(Question.OPTION_KEYS);
                wrong.remove(question.getCorrectOption());
                choice = wrong.get(random.nextInt(wrong.size()));
            }
            answers.add(new AttemptAnswer(a, question, choice));
        }
        a.finish(answers, start.plusMinutes(Math.max(3, test.getDurationMinutes() - 4)));
        attempts.save(a);
    }

    /**
     * The demo handbook is generated by code, so its PDF can be recreated exactly if it was lost (for example,
     * it was saved on a container disk that was reset before PDFs were kept in the database).
     */
    private void restoreHandbookFile() throws IOException {
        Optional<StudyDocument> handbook = studyDocuments.findFirstByTitleOrderByIdAsc(DemoHandbook.TITLE);
        if (handbook.isEmpty() || documents.hasStoredFile(handbook.get().getId())
                || documents.content(handbook.get()).isPresent()) {
            return;
        }
        Path pdf = Files.createTempFile("drivewise-handbook", ".pdf");
        try {
            DemoHandbook.write(pdf);
            documents.restoreFile(handbook.get().getId(), pdf);
            log.info("Restored the PDF of the demo handbook");
        } finally {
            Files.deleteIfExists(pdf);
        }
    }

    private void seedEvaluation(StudyDocument handbook, LocalDateTime now) {
        Object[][] cases = {
                {"What shape and colour is a warning sign?", 2},
                {"What does a blue circular road sign mean?", 2},
                {"What must I do at a STOP sign?", 2},
                {"What does an amber traffic light mean?", 3},
                {"Can I cross a solid line in the middle of the road?", 3},
                {"Which side of the road do vehicles drive on in Nepal?", 4},
                {"Where am I not allowed to overtake?", 4},
                {"Who has priority at a roundabout?", 5},
                {"On a narrow mountain road, which vehicle should give way?", 5},
                {"How far behind the car in front should I stay when it is raining?", 6},
                {"Which headlights should I use in fog?", 6},
                {"Does the pillion passenger on a motorbike need a helmet?", 7},
                {"How do I check the engine oil level?", 8},
                {"What is the bluebook?", 9},
                {"What is the ambulance phone number in Nepal?", 10},
                {"Should I move an injured person after a crash?", 10},
                {"Can I use the horn in the Kathmandu Valley?", 11},
                {"Am I allowed to park on the footpath?", 11},
        };
        for (Object[] c : cases) {
            evalCases.save(new EvalCase((String) c[0], handbook, (Integer) c[1], now));
        }
        for (String outOfScope : List.of("What is the capital city of Australia?", "How do I bake a chocolate cake?",
                "Who won the football World Cup in 2018?", "Which smartphone has the best camera this year?")) {
            evalCases.save(new EvalCase(outOfScope, null, null, now));
        }
    }

    private List<Question> seedQuestions(User author) {
        List<Question> list = new ArrayList<>();
        // Road signs (0-4)
        list.add(q(author, Topic.ROAD_SIGNS, "What shape and colour is a warning sign?",
                "A blue circle", "A triangle with a red border", "A red octagon", "A blue rectangle", "B",
                "Warning signs are triangles with a red border. They warn of a hazard ahead."));
        list.add(q(author, Topic.ROAD_SIGNS, "What does a red octagon (eight-sided) sign mean?",
                "Give way", "No parking", "Stop completely at the line", "Hospital ahead", "C",
                "The STOP sign is a red octagon. You must stop completely and go only when the road is clear."));
        list.add(q(author, Topic.ROAD_SIGNS, "A circular sign with a red border usually...",
                "gives information", "tells you what you must not do", "tells you what you must do", "warns of a hazard", "B",
                "Circles with a red border are prohibitory signs, for example no entry or no overtaking."));
        list.add(q(author, Topic.ROAD_SIGNS, "Blue circular signs are...",
                "mandatory signs", "warning signs", "information signs", "temporary signs", "A",
                "Blue circles are mandatory signs: they tell you what you must do, such as turn left only."));
        list.add(q(author, Topic.ROAD_SIGNS, "What does an upside-down triangle sign mean?",
                "Stop", "Give way", "No entry", "One-way street", "B",
                "The GIVE WAY sign is an upside-down triangle: slow down and let traffic on the main road pass."));
        // Traffic rules (5-10, 29)
        list.add(q(author, Topic.TRAFFIC_RULES, "In Nepal, vehicles drive on which side of the road?",
                "The right side", "The left side", "The centre", "Either side", "B",
                "Vehicles in Nepal keep to the left side of the road."));
        list.add(q(author, Topic.TRAFFIC_RULES, "On which side should you overtake another vehicle?",
                "On the left", "On the right", "On either side", "On the footpath", "B",
                "Overtake only on the right side of the vehicle in front, after checking it is safe."));
        list.add(q(author, Topic.TRAFFIC_RULES, "What does a solid line in the centre of the road mean?",
                "You may overtake when it is safe", "You must not cross it or overtake", "Parking is allowed",
                "It is a bus lane", "B", "A solid centre line means no crossing and no overtaking."));
        list.add(q(author, Topic.TRAFFIC_RULES, "At a roundabout, you should give way to vehicles...",
                "coming from your left", "coming from your right, already on the roundabout", "behind you",
                "entering after you", "B", "Give way to traffic from the right that is already on the roundabout."));
        list.add(q(author, Topic.TRAFFIC_RULES, "What does an amber (yellow) traffic light mean?",
                "Speed up to get through", "Stop, unless you are too close to stop safely", "Go", "Turn left only", "B",
                "Amber means stop unless you are so close to the line that stopping would be unsafe."));
        list.add(q(author, Topic.TRAFFIC_RULES, "On a narrow mountain road, which vehicle should give way?",
                "The vehicle going uphill", "The vehicle going downhill", "The larger vehicle", "The faster vehicle", "B",
                "The downhill vehicle gives way, because it is harder for an uphill vehicle to stop and restart."));
        // Safe driving (11-16)
        list.add(q(author, Topic.SAFE_DRIVING, "What is the two-second rule used for?",
                "Timing traffic lights", "Keeping a safe following distance", "Measuring your speed",
                "Warming up the engine", "B", "Stay at least two seconds behind the vehicle in front."));
        list.add(q(author, Topic.SAFE_DRIVING, "On a wet road, the gap to the vehicle in front should be at least...",
                "one second", "two seconds", "four seconds", "ten seconds", "C",
                "In rain or on a wet road, double the gap to at least four seconds."));
        list.add(q(author, Topic.SAFE_DRIVING, "Which lights should you use in fog?",
                "High beam", "Low beam or fog lights", "No lights", "Interior lights", "B",
                "High beam reflects off fog and reduces what you can see; use low beam or fog lights."));
        list.add(q(author, Topic.SAFE_DRIVING, "If you double your speed, the braking distance becomes about...",
                "the same", "twice as long", "four times as long", "half as long", "C",
                "Braking distance grows with the square of speed: double the speed, about four times the distance."));
        list.add(q(author, Topic.SAFE_DRIVING, "Can you use a mobile phone while driving?",
                "Yes, for short calls", "Yes, while waiting at junctions", "No - stop in a safe place first",
                "Yes, if you hold the wheel with one hand", "C",
                "Phones take your attention off the road. Stop in a safe place before using one."));
        list.add(q(author, Topic.SAFE_DRIVING, "Who must wear a helmet on a motorcycle?",
                "Only the rider", "Only the pillion passenger", "Both the rider and the pillion passenger",
                "Nobody inside the city", "C", "Riders and pillion passengers must wear a fastened helmet on every trip."));
        // Vehicle & mechanics (17-21)
        list.add(q(author, Topic.VEHICLE_MECHANICS, "How do you check the engine oil level?",
                "With the dipstick", "With the fuel gauge", "With the speedometer", "With a tyre gauge", "A",
                "Use the dipstick when the engine is cold and the vehicle is on level ground."));
        list.add(q(author, Topic.VEHICLE_MECHANICS, "What is the purpose of the clutch?",
                "To steer the vehicle", "To disconnect the engine from the wheels to change gear",
                "To cool the engine", "To charge the battery", "B",
                "The clutch lets you change gear smoothly and stop without stalling."));
        list.add(q(author, Topic.VEHICLE_MECHANICS, "The red oil-pressure warning light comes on. What should you do?",
                "Ignore it", "Drive faster to reach a garage", "Stop safely and switch off the engine",
                "Pour water into the engine", "C", "Red warning lights mean stop safely as soon as possible."));
        list.add(q(author, Topic.VEHICLE_MECHANICS, "Why are worn tyres dangerous?",
                "They are noisy", "They have poor grip, especially on wet roads", "They use more fuel",
                "They look old", "B", "Worn tread gives poor grip, particularly on wet roads."));
        list.add(q(author, Topic.VEHICLE_MECHANICS, "Your engine has overheated. What should you never do?",
                "Stop the vehicle", "Switch off the engine", "Open the hot radiator cap", "Wait for it to cool", "C",
                "Never open a hot radiator cap or pour cold water on an overheated engine."));
        // First aid (22-26)
        list.add(q(author, Topic.FIRST_AID, "What is the ambulance phone number in Nepal?",
                "100", "101", "102", "103", "C", "Police 100, fire 101, ambulance 102, traffic police 103."));
        list.add(q(author, Topic.FIRST_AID, "What is the traffic police phone number in Nepal?",
                "100", "101", "102", "103", "D", "Police 100, fire 101, ambulance 102, traffic police 103."));
        list.add(q(author, Topic.FIRST_AID, "After a crash, should you move an injured person?",
                "Yes, always move them to the roadside", "No, unless they are in danger from fire or traffic",
                "Yes, and give them water", "Yes, sit them up straight", "B",
                "Moving an injured person can make a spinal injury worse."));
        list.add(q(author, Topic.FIRST_AID, "How should you stop heavy bleeding?",
                "Press firmly on the wound with a clean cloth", "Pour water on it", "Leave it uncovered",
                "Give the person food", "A", "Firm pressure with a clean cloth stops most heavy bleeding."));
        list.add(q(author, Topic.FIRST_AID, "What should you do first when you stop at an accident?",
                "Switch on hazard lights and place a warning triangle", "Leave quickly", "Call a friend",
                "Move the damaged vehicles", "A", "Make the scene safe first so approaching traffic is warned."));
        // Environment (27-28, 30-31)
        list.add(q(author, Topic.ENVIRONMENT, "When may you use the horn in the Kathmandu Valley?",
                "Whenever you like", "Only when needed to warn of danger", "Only at night", "At every junction", "B",
                "Unnecessary use of the horn is banned in the Kathmandu Valley."));
        list.add(q(author, Topic.ENVIRONMENT, "You are parked and waiting for a long time. What should you do?",
                "Keep the engine running", "Switch off the engine", "Rev the engine", "Use the horn", "B",
                "Idling wastes fuel and pollutes the air."));
        list.add(q(author, Topic.TRAFFIC_RULES, "What is the 'bluebook'?",
                "A road map", "The vehicle's registration certificate", "A fine receipt", "A learner's guide", "B",
                "The bluebook shows the vehicle is registered and its tax is paid."));
        list.add(q(author, Topic.ENVIRONMENT, "Where are you allowed to park?",
                "On the footpath", "At a bus stop", "In a permitted parking place", "In front of a gate", "C",
                "Never park on a footpath, at a bus stop, near a junction or in front of a gate."));
        list.add(q(author, Topic.ENVIRONMENT, "Which sticker shows that a vehicle passed the emission test?",
                "The insurance sticker", "The pollution test sticker", "The licence sticker", "The bluebook", "B",
                "Vehicles must pass the pollution test and display the valid sticker."));
        return questions.saveAll(list);
    }

    private static Question q(User author, Topic topic, String text, String a, String b, String c, String d,
                              String correct, String explanation) {
        return new Question(text, a, b, c, d, correct, explanation, topic, author);
    }
}
