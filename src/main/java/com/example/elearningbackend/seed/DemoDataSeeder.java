package com.example.elearningbackend.seed;

import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Category;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Course;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Lesson;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Section;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.repository.CategoryRepository;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.repository.CourseRepository;
import com.example.elearningbackend.modules.instructors.infrastructure.persistence.entity.InstructorProfile;
import com.example.elearningbackend.modules.instructors.infrastructure.persistence.entity.Qualification;
import com.example.elearningbackend.modules.instructors.infrastructure.persistence.entity.QualificationDocument;
import com.example.elearningbackend.modules.instructors.infrastructure.persistence.entity.SocialLink;
import com.example.elearningbackend.modules.instructors.infrastructure.persistence.repository.InstructorProfileRepository;
import com.example.elearningbackend.modules.storage.application.port.StorageService;
import com.example.elearningbackend.modules.storage.application.service.StorageCleanup;
import com.example.elearningbackend.modules.users.infrastructure.persistence.entity.Role;
import com.example.elearningbackend.modules.users.infrastructure.persistence.entity.User;
import com.example.elearningbackend.modules.users.infrastructure.persistence.repository.RoleRepository;
import com.example.elearningbackend.modules.users.infrastructure.persistence.repository.UserRepository;
import org.springframework.core.annotation.Order;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Creates demo users, instructors and courses. Runs only when
 * app.seed.demo=true
 * (environment variable SEED_DEMO=true) and only if the demo admin does not
 * exist yet.
 * NEVER enable this in production: every demo account has a publicly known
 * password.
 */
@Component
@Order(1)
@ConditionalOnProperty(name = "app.seed.demo", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class DemoDataSeeder implements CommandLineRunner {

    private static final String PASSWORD = "Demo12345!";
    private static final String ADMIN_EMAIL = "admin@demo.test";

    private static final Color[][] PALETTE = {
            { new Color(0x2563EB), new Color(0x1E3A8A) },
            { new Color(0x059669), new Color(0x064E3B) },
            { new Color(0xDB2777), new Color(0x831843) },
            { new Color(0xD97706), new Color(0x78350F) },
            { new Color(0x7C3AED), new Color(0x4C1D95) },
            { new Color(0x0891B2), new Color(0x164E63) },
    };

    private final UserRepository users;
    private final RoleRepository roles;
    private final InstructorProfileRepository profiles;
    private final CategoryRepository categories;
    private final CourseRepository courses;
    private final StorageService storage;
    private final StorageCleanup cleanup;
    private final PasswordEncoder encoder;
    private final PlatformTransactionManager txManager;

    private Map<String, Category> categoryByName;
    private int colorCounter = 0;

    @Override
    public void run(String... args) {
        System.setProperty("java.awt.headless", "true");

        if (users.existsByEmail(ADMIN_EMAIL)) {
            log.info("Demo data already exists, skipping the seeder.");
            return;
        }
        new TransactionTemplate(txManager).executeWithoutResult(status -> seed());
        log.info("Demo data created. All demo accounts use the password {}", PASSWORD);
    }

    // =====================================================================
    // Data
    // =====================================================================

    private void seed() {
        categoryByName = categories.findAll().stream().collect(Collectors.toMap(Category::getName, c -> c));
        String hash = encoder.encode(PASSWORD);

        Role learner = role("LEARNER");
        Role instructorRole = role("INSTRUCTOR");
        Role adminRole = role("ADMIN");

        User admin = user("admin@demo.test", "Demo Admin", hash, true, "ACTIVE", learner, adminRole);

        User sarah = user("sarah.khan@demo.test", "Sarah Khan", hash, true, "ACTIVE", learner, instructorRole);
        User rahim = user("rahim.ahmed@demo.test", "Rahim Ahmed", hash, true, "ACTIVE", learner, instructorRole);
        User nadia = user("nadia.islam@demo.test", "Nadia Islam", hash, true, "ACTIVE", learner, instructorRole);
        User tanvir = user("tanvir.hasan@demo.test", "Tanvir Hasan", hash, true, "ACTIVE", learner);
        User mim = user("mim.akter@demo.test", "Mim Akter", hash, true, "ACTIVE", learner);

        user("karim@demo.test", "Karim Uddin", hash, true, "ACTIVE", learner);
        user("lina@demo.test", "Lina Chowdhury", hash, true, "ACTIVE", learner);
        user("omar@demo.test", "Omar Faruk", hash, true, "ACTIVE", learner);
        user("newuser@demo.test", "New User", hash, false, "ACTIVE", learner);
        user("banned.user@demo.test", "Banned User", hash, true, "BANNED", learner);

        // ----- instructors -----
        InstructorProfile sarahProfile = profile(sarah, "Senior Java Developer and Trainer",
                "I have built backend systems for banks and startups for more than ten years and have taught "
                        + "over two thousand students how to write clean, testable Java.",
                "Java, Spring Boot, Microservices", InstructorProfile.APPROVED, admin.getId(), null);
        qualification(sarahProfile, "DEGREE", "BSc in Computer Science and Engineering",
                "Bangladesh University of Engineering and Technology", "Computer Science", 2008, 2012, true);
        qualification(sarahProfile, "CERTIFICATION", "Oracle Certified Professional, Java SE",
                "Oracle", "Java", 2015, 2015, true);
        link(sarahProfile, "LINKEDIN", "https://www.linkedin.com/in/demo-sarah-khan");
        link(sarahProfile, "GITHUB", "https://github.com/demo-sarah-khan");
        profiles.saveAndFlush(sarahProfile);

        InstructorProfile rahimProfile = profile(rahim, "Data Scientist and Educator",
                "I work with data every day, turning messy spreadsheets and databases into decisions, and "
                        + "I love explaining statistics without the jargon.",
                "Python, SQL, Machine Learning", InstructorProfile.APPROVED, admin.getId(), null);
        qualification(rahimProfile, "DEGREE", "MSc in Statistics",
                "University of Dhaka", "Statistics", 2012, 2014, true);
        link(rahimProfile, "LINKEDIN", "https://www.linkedin.com/in/demo-rahim-ahmed");
        link(rahimProfile, "WEBSITE", "https://example.com/rahim");
        profiles.saveAndFlush(rahimProfile);

        InstructorProfile nadiaProfile = profile(nadia, "Product Designer",
                "I design apps and websites used by millions of people, and I teach the habits that make "
                        + "interfaces clear, kind and fast to build.",
                "UI Design, UX Research, Figma", InstructorProfile.APPROVED, admin.getId(), null);
        qualification(nadiaProfile, "DEGREE", "BA in Graphic Design",
                "Chittagong University of Engineering and Technology", "Design", 2010, 2014, true);
        qualification(nadiaProfile, "EXPERIENCE", "Lead Product Designer, 8 years",
                "Various technology companies", "Product design", 2016, 2024, true);
        link(nadiaProfile, "LINKEDIN", "https://www.linkedin.com/in/demo-nadia-islam");
        link(nadiaProfile, "PINTEREST", "https://www.pinterest.com/demo-nadia-islam");
        link(nadiaProfile, "INSTAGRAM", "https://www.instagram.com/demo.nadia.islam");
        profiles.saveAndFlush(nadiaProfile);

        // ----- applications waiting for an admin -----
        InstructorProfile tanvirProfile = profile(tanvir, "Cloud Engineer",
                "I run cloud infrastructure for a mid-sized company and would like to teach people how to "
                        + "deploy applications reliably.",
                "AWS, Docker, Linux", InstructorProfile.PENDING, null, null);
        qualification(tanvirProfile, "CERTIFICATION", "AWS Certified Solutions Architect, Associate",
                "Amazon Web Services", "Cloud computing", 2022, 2022, false);
        link(tanvirProfile, "GITHUB", "https://github.com/demo-tanvir-hasan");
        profiles.saveAndFlush(tanvirProfile);

        InstructorProfile mimProfile = profile(mim, "Language Teacher",
                "I teach English to adults.",
                "English", InstructorProfile.REJECTED, admin.getId(),
                "Please upload a certificate that proves your teaching qualification and extend your bio "
                        + "so learners know what to expect.");
        qualification(mimProfile, "EXPERIENCE", "English teacher, 3 years", "Local language school",
                "English", 2021, 2024, false);
        profiles.saveAndFlush(mimProfile);

        // ----- courses -----
        course(sarahProfile, "Programming", "Java Programming for Beginners",
                "Write your first real programs, step by step",
                "A friendly introduction to Java for people who have never programmed. You will install the tools, "
                        + "learn the core language and finish by building small programs of your own.",
                "BEGINNER", "English", "29.99", Course.PUBLISHED, null, false, new String[][] {
                        { "Getting started", "What is Java and why learn it", "Installing the JDK and an editor",
                                "Your first program" },
                        { "The core language", "Variables and data types", "Making decisions and repeating work",
                                "Writing methods" },
                        { "Object-oriented Java", "Classes and objects", "Inheritance and interfaces",
                                "Lists, sets and maps" } });

        course(sarahProfile, "Programming", "Spring Boot REST APIs from Scratch",
                "Build and secure a real backend",
                "Learn how professional teams build web backends with Spring Boot. You will design a REST API, "
                        + "connect it to a database, validate input and protect it with authentication.",
                "INTERMEDIATE", "English", "49.00", Course.PUBLISHED, null, false, new String[][] {
                        { "Project setup", "How a Spring Boot application is structured", "Your first controller",
                                "Configuration and profiles" },
                        { "Building the API", "Entities and repositories", "Services and validation",
                                "Error handling" },
                        { "Securing the API", "Passwords and hashing", "Tokens and login", "Roles and permissions" } });

        course(sarahProfile, "Programming", "Advanced Java Concurrency",
                "Threads, locks and the memory model without the fear",
                "A deep dive into writing correct concurrent programs. This course is still being recorded, "
                        + "so its video lessons are empty until the instructor uploads them.",
                "ADVANCED", "English", "59.00", Course.DRAFT, null, true, new String[][] {
                        { "Threads in practice", "Creating and joining threads", "Shared state and race conditions",
                                "Locks and atomics" },
                        { "Higher-level tools", "Executors and futures", "Concurrent collections",
                                "Testing concurrent code" } });

        course(rahimProfile, "Data Science", "Data Analysis with Python",
                "From a messy spreadsheet to a clear answer",
                "Learn to load, clean and explore data with Python and pandas. Each section ends with a small "
                        + "project on realistic data so you can practise what you learned.",
                "BEGINNER", "English", "39.50", Course.PUBLISHED, null, false, new String[][] {
                        { "Python for data work", "Setting up your environment", "Working with lists and dictionaries",
                                "Reading files" },
                        { "Cleaning data", "Finding missing values", "Fixing types and duplicates",
                                "Combining tables" },
                        { "Exploring and showing results", "Summary statistics", "Charts that tell a story",
                                "Writing up your findings" } });

        course(rahimProfile, "Programming", "SQL in a Weekend",
                "Ask databases real questions with a free, short course",
                "A free, fast introduction to SQL. In a few hours you will be able to read data from tables, "
                        + "combine tables and summarise results like an analyst.",
                "ALL_LEVELS", "English", "0.00", Course.PUBLISHED, null, false, new String[][] {
                        { "Reading data", "Tables, rows and columns", "SELECT and WHERE", "Sorting and limiting" },
                        { "Combining and summarising", "Joins explained with pictures", "GROUP BY and aggregates",
                                "Subqueries" } });

        course(rahimProfile, "Data Science", "Machine Learning Basics",
                "Understand how models learn, before you use a library",
                "An intuitive tour of the main ideas of machine learning: features, training, overfitting and "
                        + "evaluation, explained with small examples you can follow on paper.",
                "INTERMEDIATE", "English", "44.00", Course.SUBMITTED, null, false, new String[][] {
                        { "The big picture", "What machine learning is and is not",
                                "Supervised and unsupervised learning", "Features and labels" },
                        { "Training models", "Linear regression", "Classification", "Overfitting and how to spot it" },
                        { "Measuring success", "Train and test data", "Accuracy, precision and recall",
                                "Next steps" } });

        course(nadiaProfile, "Design", "UI Design Fundamentals",
                "The rules behind interfaces that feel right",
                "Learn the building blocks of good interface design: layout, colour, typography and spacing. "
                        + "You will practise by improving real screens, not by memorising rules.",
                "BEGINNER", "English", "24.99", Course.PUBLISHED, null, false, new String[][] {
                        { "Seeing like a designer", "What makes an interface clear", "Hierarchy and contrast",
                                "Layout and spacing" },
                        { "Colour and type", "Choosing a colour palette", "Typography basics",
                                "Accessibility from the start" },
                        { "Putting it together", "Designing a sign-up screen", "Reviewing your own work",
                                "Building a small portfolio" } });

        course(sarahProfile, "Programming", "Mathematical Programming With Fortran",
                "Lets bring the math from paper to screen",
                "Learn way of mathematical programmming: Number System, Vector, Scaler and Computational Geometry. "
                        + "You will practise by improving real screens, not by memorising rules.",
                "Intermediate", "Bangla", "24.99", Course.PUBLISHED, null, false, new String[][] {
                        { "Seeing like a designer", "What makes an interface clear", "Hierarchy and contrast",
                                "Layout and spacing" },
                        { "Colour and type", "Choosing a colour palette", "Typography basics",
                                "Accessibility from the start" },
                        { "Putting it together", "Designing a sign-up screen", "Reviewing your own work",
                                "Building a small portfolio" } });

        course(nadiaProfile, "Design", "Figma for Product Designers",
                "Work faster with components and auto layout",
                "A hands-on course on Figma for people who want to design whole products, not single screens. "
                        + "It covers components, variants, auto layout and design systems.",
                "INTERMEDIATE", "English", "34.00", Course.REJECTED,
                "The lessons are too short and there are not enough practical examples. Please add at least one "
                        + "full exercise per section and expand the description.",
                false, new String[][] {
                        { "Figma essentials", "The interface in ten minutes", "Frames and layers",
                                "Reusable components" },
                        { "Systems", "Variants and properties", "Auto layout", "Building a design system" } });
    }

    // =====================================================================
    // Builders
    // =====================================================================

    private Role role(String name) {
        return roles.findByName(name).orElseThrow(() -> new IllegalStateException(name + " role missing"));
    }

    private User user(String email, String fullName, String hash, boolean verified, String status, Role... userRoles) {
        User u = new User();
        u.setEmail(email);
        u.setFullName(fullName);
        u.setPasswordHash(hash);
        u.setAuthProvider("LOCAL");
        u.setEmailVerified(verified);
        u.setStatus(status);
        for (Role r : userRoles) {
            u.getRoles().add(r);
        }
        String key = storage.store("avatars", initialsImage(fullName), "png");
        cleanup.deleteIfRolledBack(key);
        u.setAvatarKey(key);
        return users.save(u);
    }

    private InstructorProfile profile(User user, String headline, String bio, String expertise,
            String status, Long reviewerId, String rejectionReason) {
        InstructorProfile p = new InstructorProfile();
        p.setUser(user);
        p.setHeadline(headline);
        p.setBio(bio);
        p.setExpertise(expertise);
        p.setApplicationStatus(status);
        p.setSubmittedAt(LocalDateTime.now().minusDays(3));
        if (reviewerId != null) {
            p.setReviewedBy(reviewerId);
            p.setReviewedAt(LocalDateTime.now().minusDays(2));
        }
        p.setRejectionReason(rejectionReason);
        return p;
    }

    private void qualification(InstructorProfile p, String type, String title, String institution,
            String field, int startYear, int endYear, boolean verified) {
        Qualification q = new Qualification();
        q.setInstructor(p);
        q.setType(type);
        q.setTitle(title);
        q.setInstitution(institution);
        q.setFieldOfStudy(field);
        q.setStartYear(startYear);
        q.setEndYear(endYear);
        q.setVerified(verified);

        byte[] pdf = simplePdf("Proof document: " + title + " - " + institution);
        String key = storage.store(pdf, "pdf");
        cleanup.deleteIfRolledBack(key);

        QualificationDocument d = new QualificationDocument();
        d.setQualification(q);
        d.setStorageKey(key);
        d.setOriginalName("proof-" + slugify(title) + ".pdf");
        d.setContentType("application/pdf");
        d.setSizeBytes(pdf.length);
        q.getDocuments().add(d);

        p.getQualifications().add(q);
    }

    private void link(InstructorProfile p, String platform, String url) {
        SocialLink l = new SocialLink();
        l.setInstructor(p);
        l.setPlatform(platform);
        l.setUrl(url);
        p.getSocialLinks().add(l);
    }

    /**
     * outline: one row per section. Element 0 is the section title, the rest are
     * lesson titles.
     * The second lesson of every section is a PDF; the others are text lessons.
     * With withVideo, an empty VIDEO lesson is added at the end of each section.
     */
    private void course(InstructorProfile instructor, String categoryName, String title, String subtitle,
            String description, String level, String language, String price, String status,
            String rejectionReason, boolean withVideo, String[][] outline) {
        Category category = categoryByName.get(categoryName);
        if (category == null) {
            throw new IllegalStateException("Unknown category " + categoryName);
        }

        Color[] colors = PALETTE[colorCounter++ % PALETTE.length];
        String thumbKey = storage.store("thumbnails", banner(title, colors[0], colors[1], 640, 360, 38), "png");
        cleanup.deleteIfRolledBack(thumbKey);

        Course c = new Course();
        c.setInstructor(instructor);
        c.setCategory(category);
        c.setTitle(title);
        c.setSlug(slugify(title));
        c.setSubtitle(subtitle);
        c.setDescription(description);
        c.setLevel(level);
        c.setLanguage(language);
        c.setPrice(new BigDecimal(price));
        c.setCurrency("USD");
        c.setWhatYouLearn(whatYouLearn(outline));
        c.setRequirements("A computer with an internet connection.\nNo previous experience is needed.");
        c.setStatus(status);
        c.setRejectionReason(rejectionReason);
        c.setThumbnailKey(thumbKey);

        LocalDateTime now = LocalDateTime.now();
        if (!Course.DRAFT.equals(status)) {
            c.setSubmittedAt(now.minusDays(2));
        }
        if (Course.PUBLISHED.equals(status)) {
            c.setPublishedAt(now.minusDays(1));
        }

        boolean freeAssigned = false;
        int sectionPosition = 0;
        for (String[] row : outline) {
            Section section = new Section();
            section.setCourse(c);
            section.setTitle(row[0]);
            section.setPosition(sectionPosition++);

            int lessonPosition = 0;
            for (int i = 1; i < row.length; i++) {
                Lesson lesson = new Lesson();
                lesson.setSection(section);
                lesson.setPosition(lessonPosition++);

                if (i == 2) {
                    byte[] pdf = simplePdf(row[i] + " - lesson notes");
                    String key = storage.store("lesson-files", new java.io.ByteArrayInputStream(pdf), "pdf");
                    cleanup.deleteIfRolledBack(key);

                    lesson.setType("PDF");
                    lesson.setTitle(row[i] + " (PDF notes)");
                    lesson.setFileKey(key);
                    lesson.setFileName(slugify(row[i]) + ".pdf");
                    lesson.setFileContentType("application/pdf");
                    lesson.setFileSizeBytes((long) pdf.length);
                    if (!freeAssigned) {
                        lesson.setFreePreview(true); // first PDF of the course is a free preview
                        freeAssigned = true;
                    }
                } else {
                    lesson.setType("TEXT");
                    lesson.setTitle(row[i]);
                    lesson.setTextContent(row[i] + ": this lesson walks through the key ideas step by step "
                            + "with worked examples. Read it slowly, try the examples yourself and note down "
                            + "any questions you still have.");
                }
                section.getLessons().add(lesson);
            }

            if (withVideo) {
                Lesson video = new Lesson();
                video.setSection(section);
                video.setPosition(lessonPosition);
                video.setType("VIDEO");
                video.setTitle(row[0] + " - video lecture");
                section.getLessons().add(video); // no file on purpose: upload one in the editor
            }
            c.getSections().add(section);
        }
        courses.save(c);
    }

    private String whatYouLearn(String[][] outline) {
        List<String> items = new ArrayList<>();
        for (String[] row : outline) {
            items.add(row[0] + ": " + row[1].toLowerCase(Locale.ROOT));
        }
        return String.join("\n", items);
    }

    private String slugify(String text) {
        String s = text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        return s.isEmpty() ? "item" : s;
    }

    // =====================================================================
    // Generated files
    // =====================================================================

    private byte[] initialsImage(String fullName) {
        StringBuilder initials = new StringBuilder();
        for (String part : fullName.trim().split("\\s+")) {
            if (!part.isEmpty() && initials.length() < 2) {
                initials.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        Color[] colors = PALETTE[Math.abs(fullName.hashCode()) % PALETTE.length];
        return banner(initials.toString(), colors[0], colors[1], 256, 256, 96);
    }

    /** A gradient picture with centred, wrapped white text. */
    private byte[] banner(String text, Color c1, Color c2, int w, int h, int fontSize) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0, 0, c1, w, h, c2));
            g.fillRect(0, 0, w, h);

            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, fontSize));
            FontMetrics fm = g.getFontMetrics();

            List<String> lines = new ArrayList<>();
            String line = "";
            for (String word : text.split(" ")) {
                String attempt = line.isEmpty() ? word : line + " " + word;
                if (fm.stringWidth(attempt) > w - 60 && !line.isEmpty()) {
                    lines.add(line);
                    line = word;
                } else {
                    line = attempt;
                }
            }
            lines.add(line);

            int y = (h - lines.size() * fm.getHeight()) / 2 + fm.getAscent();
            for (String l : lines) {
                g.drawString(l, (w - fm.stringWidth(l)) / 2, y);
                y += fm.getHeight();
            }
        } finally {
            g.dispose();
        }

        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Could not create image", e);
        }
    }

    /** A valid one-page PDF with a single line of text (ASCII only). */
    private byte[] simplePdf(String text) {
        String safe = text.replaceAll("[^A-Za-z0-9 .,:;-]", " ");
        String stream = "BT /F1 18 Tf 72 720 Td (" + safe + ") Tj ET";

        List<String> objects = List.of(
                "<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R "
                        + "/Resources << /Font << /F1 5 0 R >> >> >>",
                "<< /Length " + stream.length() + " >>\nstream\n" + stream + "\nendstream",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>");

        StringBuilder pdf = new StringBuilder("%PDF-1.4\n");
        List<Integer> offsets = new ArrayList<>();
        for (int i = 0; i < objects.size(); i++) {
            offsets.add(pdf.length());
            pdf.append(i + 1).append(" 0 obj\n").append(objects.get(i)).append("\nendobj\n");
        }
        int xref = pdf.length();
        pdf.append("xref\n0 ").append(objects.size() + 1).append("\n0000000000 65535 f \n");
        for (int offset : offsets) {
            pdf.append(String.format(Locale.ROOT, "%010d 00000 n \n", offset));
        }
        pdf.append("trailer\n<< /Size ").append(objects.size() + 1).append(" /Root 1 0 R >>\n")
                .append("startxref\n").append(xref).append("\n%%EOF\n");

        return pdf.toString().getBytes(StandardCharsets.US_ASCII);
    }
}