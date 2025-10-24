package coderlab.googe_form.dto;

import coderlab.googe_form.model.StudentInfo;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
public class SubmitFormulaireRequest {
    private UUID formulaireId;
    private StudentInfosDTO studentInfosDTO;
    private List<ReponseQuestionRequest> reponses;
}
