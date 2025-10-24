package coderlab.googe_form.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.GenericGenerator;

import java.util.List;
import java.util.UUID;

@Entity
@Getter
@Setter
public class FormulaireQuestion {
    @Id
    @GeneratedValue(generator = "UUID")
    @GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    private String type;
    private String questionText;
    //private String reponseCorrecte;
    private Integer note;
    private Integer ordre;

    @ElementCollection
    private List<String> reponsesCorrectes;

    @ElementCollection
    private List<String> options;

    @ManyToOne
    @JoinColumn(name = "formulaire_id")
    @JsonBackReference("formulaire-question")
    private Formulaire formulaire;

    @ManyToOne
    @JoinColumn(name = "section_id")
    @JsonBackReference("section-question")
    private Section section;
}
