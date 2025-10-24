package coderlab.googe_form.controller;

import coderlab.googe_form.model.Formulaire;
import coderlab.googe_form.model.FormulaireQuestion;
import coderlab.googe_form.model.Section;
import coderlab.googe_form.repository.FormulaireQuestionRepository;
import coderlab.googe_form.repository.FormulaireRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.*;

@RestController
@RequestMapping("/formulaire")
@CrossOrigin(origins = "http://localhost:4200")
public class FormulaireController {

    private final FormulaireRepository repository;
    private final FormulaireQuestionRepository questionRepository;

    public FormulaireController(FormulaireRepository repository ,  FormulaireQuestionRepository questionRepository) {
        this.repository = repository;
        this.questionRepository = questionRepository;
    }

    @PostMapping("/create")
    public ResponseEntity<Formulaire> create(@RequestBody Formulaire form) {

        if (form.getSections() != null) {
            int sectionOrdre = 1;
            for (Section section : form.getSections()) {
                section.setFormulaire(form);
                section.setOrdre(sectionOrdre++);

                if (section.getQuestions() != null) {
                    int questionOrdre = 1;
                    for (FormulaireQuestion q : section.getQuestions()) {
                        q.setSection(section);
                        q.setFormulaire(form);
                        q.setOrdre(questionOrdre++);
                    }
                }
            }
        }

        if (form.getQuestions() != null) {
            int questionOrdre = 1;
            for (FormulaireQuestion q : form.getQuestions()) {
                q.setFormulaire(form);
                q.setOrdre(questionOrdre++);
            }
        }

        Formulaire savedForm = repository.save(form);

        if (savedForm.getSections() != null) {
            for (Section section : savedForm.getSections()) {
                section.setFormulaire(null);
                if (section.getQuestions() != null) {
                    for (FormulaireQuestion q : section.getQuestions()) {
                        q.setFormulaire(null);
                        q.setSection(null);
                    }
                }
            }
        }
        if (savedForm.getQuestions() != null) {
            for (FormulaireQuestion q : savedForm.getQuestions()) {
                q.setFormulaire(null);
            }
        }

        return ResponseEntity.ok(savedForm);
    }


    @PutMapping("/{id}/activate")
    public Formulaire activate(@PathVariable UUID id) {
        Formulaire f = repository.findById(id).orElseThrow();
        f.setActive(true);
        return repository.save(f);
    }

    @PutMapping("/{id}/desactivate")
    public Formulaire deactivate(@PathVariable UUID id) {
        Formulaire f = repository.findById(id).orElseThrow();
        f.setActive(false);
        return repository.save(f);
    }

    @GetMapping("/all")
    public List<Formulaire> getAll() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Formulaire> getById(@PathVariable UUID id) {
        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/list")
    public List<Formulaire> getPublicFormulaires() {
        return repository.findByActiveTrue();
    }

    @PostMapping("/import-csv")
    public ResponseEntity<List<FormulaireQuestion>> importCsv(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        List<FormulaireQuestion> questions = new ArrayList<>();
        try (BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(file.getInputStream()))) {
            String line;
            boolean firstLine = true;
            Map<String, Section> sectionMap = new HashMap<>();
            while ((line = bufferedReader.readLine()) != null) {
                if (firstLine) {
                    firstLine = false;
                    continue;
                }
                String[] columns = line.split(",");
                String sectionTitle = columns[0].trim();
                String questionText = columns[1].trim();
                int points = Integer.parseInt(columns[2].trim());
                String type = columns[3].trim();
                List<String> options = new ArrayList<>();
                List<String> reponsesCorrectes = new ArrayList<>();

                for (int i = 4; i < columns.length; i += 2) {
                    String option = columns[i].trim();
                    if (!option.isEmpty()) {
                        options.add(option);
                        if (i + 1 < columns.length) {
                            boolean correct = Boolean.parseBoolean(columns[i + 1].trim());
                            if (correct) {
                                reponsesCorrectes.add(option);
                            }
                        }
                    }
                }

                FormulaireQuestion question = new FormulaireQuestion();
                question.setQuestionText(questionText);
                question.setType(type);
                question.setNote(points);
                question.setOptions(options);
                question.setReponsesCorrectes(reponsesCorrectes);

                Section section = sectionMap.computeIfAbsent(sectionTitle, t -> {
                    Section s = new Section();
                    s.setTitre(t);
                    return s;
                });

                question.setSection(section);
                if (section.getQuestions() == null) {
                    section.setQuestions(new ArrayList<>());
                }
                section.getQuestions().add(question);
                questions.add(question);
            }
            return ResponseEntity.ok(questions);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

}
