package coderlab.googe_form.controller;

import coderlab.googe_form.dto.SubmitFormulaireRequest;
import coderlab.googe_form.model.*;
import coderlab.googe_form.repository.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.text.Normalizer;
import java.util.*;

@RestController
@RequestMapping("/reponse")
@CrossOrigin(origins = "http://localhost:4200")
public class ReponseController {

    private final FormulaireRepository formulaireRepository;
    private final ReponseFormulaireUtilisateurRepository reponseFormulaireUtilisateurRepository;
    private final StudentInfoRepository studentInfoRepository;
    private final GroupeRepository groupeRepository;
    private final FormulaireQuestionRepository formulaireQuestionRepository;

    public ReponseController(FormulaireRepository formulaireRepository,
                             ReponseFormulaireUtilisateurRepository reponseFormulaireUtilisateurRepository,
                             StudentInfoRepository studentInfoRepository , GroupeRepository groupeRepository, FormulaireQuestionRepository formulaireQuestionRepository) {
        this.formulaireRepository = formulaireRepository;
        this.reponseFormulaireUtilisateurRepository = reponseFormulaireUtilisateurRepository;
        this.studentInfoRepository = studentInfoRepository;
        this.groupeRepository = groupeRepository;
        this.formulaireQuestionRepository = formulaireQuestionRepository;
    }

    @GetMapping("/check-existing-response")
    public ResponseEntity<Boolean> hasAlreadyAnswered(@RequestParam String std, @RequestParam UUID formulaireId) {
        var student = studentInfoRepository.findByStd(std);
        if (student == null) {
            return ResponseEntity.ok(false);
        }

        boolean exists = reponseFormulaireUtilisateurRepository.existsByStudentIdAndFormulaireId(student.getId(), formulaireId);
        return ResponseEntity.ok(exists);
    }

    @GetMapping("/notes/{formulaireId}")
    public ResponseEntity<List<Map<String, Object>>> getNotes(@PathVariable UUID formulaireId) {
        var reponses = reponseFormulaireUtilisateurRepository.findByFormulaireId(formulaireId);

        List<Map<String, Object>> result = reponses.stream().map(r -> {
            Map<String, Object> map = new HashMap<>();
            map.put("nom", r.getStudent().getNom());
            map.put("prenom", r.getStudent().getPrenom());
            map.put("std", r.getStudent().getStd());
            map.put("totalPoints", r.getTotalPoints());

            List<Map<String, Object>> detailsReponses = r.getReponses().stream().map(rep -> {
                Map<String, Object> detail = new HashMap<>();
                var question = formulaireQuestionRepository.findById(rep.getQuestionId()).orElse(null);

                detail.put("questionId", rep.getQuestionId());
                detail.put("questionText", question != null ? question.getQuestionText() : "");
                detail.put("reponseCorrecte", question != null ? question.getReponsesCorrectes() : "");
                detail.put("reponseUtilisateur", rep.getReponseUtilisateur());
                return detail;
            }).toList();

            map.put("reponses", detailsReponses);
            return map;
        }).toList();

        return ResponseEntity.ok(result);
    }

    @PostMapping("/submit")
    public ResponseEntity<Map<String, Object>> submitFormulaire(@RequestBody SubmitFormulaireRequest request) {
        int totalNote = 0;
        var reponseFormulaire = new ReponseFormulaireUtilisateur();
        var formulaire = formulaireRepository.findById(request.getFormulaireId())
                .orElseThrow(() -> new RuntimeException("Formulaire non trouvé"));
        var student = studentInfoRepository.findByStd(request.getStudentInfosDTO().getStd());

        if (student == null) {
            student = new StudentInfo();
            student.setStd(request.getStudentInfosDTO().getStd());
            student.setNom(request.getStudentInfosDTO().getNom());
            student.setPrenom(request.getStudentInfosDTO().getPrenom());
            student.setRepository_git(request.getStudentInfosDTO().getRepository_git());

            UUID groupeId = UUID.fromString(request.getStudentInfosDTO().getGroupeId());
            Groupe groupe = groupeRepository.findById(groupeId)
                    .orElseThrow(() -> new RuntimeException("Groupe introuvable"));
            student.setGroupe(groupe);
            student = studentInfoRepository.save(student);
        }

        reponseFormulaire.setFormulaire(formulaire);
        reponseFormulaire.setStudent(student);

        var listResponse = request.getReponses().stream().map(rq -> {
            ReponseChaqueQuestion rcq = new ReponseChaqueQuestion();
            rcq.setQuestionId(rq.getQuestionId());

            if (rq.getAnswer() instanceof List) {
                rcq.setReponseUtilisateur(String.join(",", (List<String>) rq.getAnswer()));
            } else {
                rcq.setReponseUtilisateur(rq.getAnswer().toString());
            }
            return rcq;
        }).toList();
        List<FormulaireQuestion> allQuestions = getAllQuestions(formulaire);

        for (ReponseChaqueQuestion rcq : listResponse) {
            var question = allQuestions.stream()
                    .filter(q -> q.getId().equals(rcq.getQuestionId()))
                    .findFirst()
                    .orElse(null);

            if (question != null) {
                List<String> correctAnswers = question.getReponsesCorrectes()
                        .stream()
                        .map(this::normalize)
                        .toList();

                List<String> userAnswers = Arrays.stream(rcq.getReponseUtilisateur().split(","))
                        .map(this::normalize)
                        .toList();

                if (new HashSet<>(userAnswers).equals(new HashSet<>(correctAnswers))) {
                    totalNote += question.getNote() != null ? question.getNote() : 0;
                }
            }
        }

        reponseFormulaire.setReponses(listResponse);
        reponseFormulaire.setTotalPoints(totalNote);
        reponseFormulaireUtilisateurRepository.save(reponseFormulaire);

        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Réponses enregistrées");
        response.put("formulaireId", request.getFormulaireId());
        response.put("totalPoints", totalNote);

        return ResponseEntity.ok(response);
    }

    private String normalize(String input) {
        if (input == null) return "";
        String result = input.trim().toLowerCase();
        result = Normalizer.normalize(result, Normalizer.Form.NFD);
        result = result.replaceAll("\\p{M}", "");
        return result;
    }

    private List<FormulaireQuestion> getAllQuestions(Formulaire formulaire) {
        List<FormulaireQuestion> allQuestions = new ArrayList<>();

        if (formulaire.getQuestions() != null) {
            allQuestions.addAll(formulaire.getQuestions());
        }

        if (formulaire.getSections() != null) {
            for (Section section : formulaire.getSections()) {
                if (section.getQuestions() != null) {
                    allQuestions.addAll(section.getQuestions());
                }
            }
        }

        return allQuestions;
    }
}

