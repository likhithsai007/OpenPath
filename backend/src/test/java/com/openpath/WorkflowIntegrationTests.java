package com.openpath;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.openpath.entity.*;
import com.openpath.entity.enums.*;
import com.openpath.repository.*;
import com.openpath.security.JwtService;
import com.openpath.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WorkflowIntegrationTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JwtService jwtService;
    @Autowired UserRepository users;
    @Autowired LearningResourceRepository resources;
    @Autowired AccessibilityReviewRepository reviews;
    @Autowired LearningPathRepository paths;
    @Autowired PathItemRepository items;
    @Autowired EnrollmentRepository enrollments;
    @Autowired ProgressRepository progress;
    @Autowired BookmarkRepository bookmarks;
    @Autowired ResourceViewEventRepository views;
    @Autowired NotificationRepository notifications;

    private User contributor;
    private User reviewer;
    private User learner;

    @BeforeEach
    void setUp() {
        notifications.deleteAll(); bookmarks.deleteAll(); progress.deleteAll(); enrollments.deleteAll();
        items.deleteAll(); paths.deleteAll(); reviews.deleteAll(); views.deleteAll(); resources.deleteAll(); users.deleteAll();
        contributor = saveUser("contributor@example.org", UserRole.CONTRIBUTOR);
        reviewer = saveUser("reviewer@example.org", UserRole.REVIEWER);
        learner = saveUser("learner@example.org", UserRole.LEARNER);
    }

    @Test
    void resourceSubmissionReviewPublicationAndDiscoveryWorkEndToEnd() throws Exception {
        String contributorToken = token(contributor);
        String reviewerToken = token(reviewer);
        String attrs = "{\"captions\":false,\"keyboardNavigation\":true,\"altText\":true,\"contrast\":true,\"documentFormat\":true}";
        String create = "{\"title\":\"Accessible guide\",\"topic\":\"Web\",\"language\":\"en\",\"level\":\"BEGINNER\",\"format\":\"ARTICLE\",\"durationMinutes\":15,\"url\":\"https://example.org/guide\",\"fileSizeMb\":0.25,\"lowBandwidth\":true,\"accessibilityAttrs\":" + mapper.writeValueAsString(attrs) + "}";

        String created = mvc.perform(post("/api/resources").header("Authorization", "Bearer " + contributorToken)
                        .contentType(MediaType.APPLICATION_JSON).content(create))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString();
        long resourceId = mapper.readTree(created).get("id").asLong();

        mvc.perform(get("/api/resources")).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(post("/api/resources/{id}/submit", resourceId).header("Authorization", "Bearer " + contributorToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUBMITTED"));
        mvc.perform(get("/api/resources/review-queue").header("Authorization", "Bearer " + contributorToken))
                .andExpect(status().isForbidden());

        String checklist = "{\"captions\":true,\"keyboardNavigation\":true,\"altText\":true,\"contrast\":true,\"documentFormat\":true}";
        mvc.perform(patch("/api/resources/{id}/review", resourceId).header("Authorization", "Bearer " + reviewerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"APPROVED\",\"checklistJson\":" + mapper.writeValueAsString(checklist) + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));
        mvc.perform(post("/api/resources/{id}/publish", resourceId).header("Authorization", "Bearer " + reviewerToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"));
        mvc.perform(get("/api/resources").param("language", "en").param("lowBandwidth", "true"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/resources/{id}", resourceId)).andExpect(status().isOk());
        assertThat(views.countByResourceId(resourceId)).isEqualTo(1);
        assertThat(reviews.findByResourceId(resourceId)).isPresent();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"captions\":false,\"keyboardNavigation\":true,\"altText\":true,\"contrast\":true,\"documentFormat\":false}",
            "{\"captions\":false,\"keyboardNavigation\":false,\"altText\":false,\"contrast\":false,\"documentFormat\":false}"
    })
    void reviewerCanApproveAndPublishWithoutSelectingEveryAccessibilityFeature(String checklist) throws Exception {
        LearningResource resource = savePublishedResource(contributor.getId(), "Reviewed article");
        resource.setStatus(ResourceStatus.SUBMITTED);
        resources.save(resource);

        mvc.perform(patch("/api/resources/{id}/review", resource.getId())
                        .header("Authorization", "Bearer " + token(reviewer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(java.util.Map.of(
                                "decision", "APPROVED", "checklistJson", checklist))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));

        AccessibilityReview review = reviews.findByResourceId(resource.getId()).orElseThrow();
        assertThat(review.getDecision()).isEqualTo(ReviewDecision.APPROVED);
        JsonNode savedChecklist = mapper.readTree(review.getChecklistJson());
        // H2 returns String-mapped JSON columns as JSON strings.
        if (savedChecklist.isTextual()) savedChecklist = mapper.readTree(savedChecklist.textValue());
        assertThat(savedChecklist).isEqualTo(mapper.readTree(checklist));

        mvc.perform(post("/api/resources/{id}/publish", resource.getId())
                        .header("Authorization", "Bearer " + token(reviewer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "invalid JSON", "null", "[]", "{}",
            "{\"captions\":\"true\",\"keyboardNavigation\":true,\"altText\":true,\"contrast\":true,\"documentFormat\":true}"
    })
    void invalidAccessibilityChecklistsCannotApproveAResource(String checklist) throws Exception {
        LearningResource resource = savePublishedResource(contributor.getId(), "Invalid review");
        resource.setStatus(ResourceStatus.SUBMITTED);
        resources.save(resource);

        mvc.perform(patch("/api/resources/{id}/review", resource.getId())
                        .header("Authorization", "Bearer " + token(reviewer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(java.util.Map.of(
                                "decision", "APPROVED", "checklistJson", checklist))))
                .andExpect(status().isUnprocessableEntity());

        assertThat(reviews.findByResourceId(resource.getId())).isEmpty();
        assertThat(resources.findById(resource.getId()).orElseThrow().getStatus()).isEqualTo(ResourceStatus.SUBMITTED);
    }

    @Test
    void invalidExternalUrlIsRejectedAndReviewerSignupRequiresInvite() throws Exception {
        String body = "{\"title\":\"Unsafe\",\"topic\":\"Web\",\"language\":\"en\",\"level\":\"BEGINNER\",\"format\":\"ARTICLE\",\"durationMinutes\":15,\"url\":\"javascript:alert(1)\",\"lowBandwidth\":true,\"accessibilityAttrs\":\"{}\"}";
        mvc.perform(post("/api/resources").header("Authorization", "Bearer " + token(contributor))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnprocessableEntity());

        String reviewerRegistration = "{\"name\":\"New Reviewer\",\"email\":\"new-reviewer@example.org\",\"password\":\"safePassword123\",\"role\":\"REVIEWER\"}";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(reviewerRegistration))
                .andExpect(status().isForbidden());
    }

    @Test
    void uploadedPdfCanBeSubmittedAndDownloadedByItsContributor() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "guide.pdf", MediaType.APPLICATION_PDF_VALUE,
                "%PDF-1.4 OpenPath upload test".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        String attrs = "{\"captions\":false,\"keyboardNavigation\":true,\"altText\":true,\"contrast\":true,\"documentFormat\":true}";

        String created = mvc.perform(multipart("/api/resources/upload").file(file)
                        .header("Authorization", "Bearer " + token(contributor))
                        .param("title", "Uploaded guide").param("topic", "Accessibility").param("language", "en")
                        .param("level", "BEGINNER").param("format", "PDF").param("durationMinutes", "12")
                        .param("lowBandwidth", "true").param("accessibilityAttrs", attrs))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.uploadedFile").value(true))
                .andExpect(jsonPath("$.originalFilename").value("guide.pdf"))
                .andReturn().getResponse().getContentAsString();
        long resourceId = mapper.readTree(created).get("id").asLong();

        mvc.perform(post("/api/resources/{id}/submit", resourceId).header("Authorization", "Bearer " + token(contributor)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUBMITTED"));
        mvc.perform(get("/api/resources/{id}/file", resourceId).header("Authorization", "Bearer " + token(contributor)))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("guide.pdf")));
    }

    @Test
    void onlyEnrolledLearnerCanUpdateProgressAndPrerequisitesAreEnforced() throws Exception {
        LearningResource firstResource = savePublishedResource(contributor.getId(), "First");
        LearningResource secondResource = savePublishedResource(contributor.getId(), "Second");
        LearningPath path = paths.save(LearningPath.builder().creatorId(contributor.getId()).title("Path").status(LearningPathStatus.PUBLISHED).build());
        PathItem first = items.save(PathItem.builder().pathId(path.getId()).resourceId(firstResource.getId()).sequenceNo(1).build());
        PathItem second = items.save(PathItem.builder().pathId(path.getId()).resourceId(secondResource.getId()).sequenceNo(2).prerequisiteItemId(first.getId()).build());
        Enrollment enrollment = enrollments.save(Enrollment.builder().pathId(path.getId()).learnerId(learner.getId()).build());

        mvc.perform(patch("/api/enrollments/{id}/progress/{itemId}", enrollment.getId(), second.getId())
                        .header("Authorization", "Bearer " + token(learner)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(patch("/api/enrollments/{id}/progress/{itemId}", enrollment.getId(), first.getId())
                        .header("Authorization", "Bearer " + token(reviewer)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/enrollments/{id}/progress/{itemId}", enrollment.getId(), first.getId())
                        .header("Authorization", "Bearer " + token(learner)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
        mvc.perform(patch("/api/enrollments/{id}/progress/{itemId}", enrollment.getId(), second.getId())
                        .header("Authorization", "Bearer " + token(learner)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk());
        assertThat(enrollments.findById(enrollment.getId()).orElseThrow().getStatus()).isEqualTo(EnrollmentStatus.COMPLETED);
    }

    private User saveUser(String email, UserRole role) {
        return users.save(User.builder().name(role.name()).email(email).passwordHash("not-used-in-jwt-test")
                .role(role).preferredLanguage("en").build());
    }

    private String token(User user) { return jwtService.generateToken(new UserPrincipal(user)); }

    private LearningResource savePublishedResource(Long contributorId, String title) {
        return resources.save(LearningResource.builder().contributorId(contributorId).title(title).topic("Web")
                .language("en").level(ResourceLevel.BEGINNER).format(ResourceFormat.ARTICLE).durationMinutes(10)
                .url("https://example.org/" + title.toLowerCase()).accessibilityAttrs("{}")
                .status(ResourceStatus.PUBLISHED).lowBandwidth(true).fileSizeMb(BigDecimal.ONE).build());
    }
}
