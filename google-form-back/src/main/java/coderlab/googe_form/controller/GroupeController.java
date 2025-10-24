package coderlab.googe_form.controller;

import coderlab.googe_form.dto.GroupeDTO;
import coderlab.googe_form.model.Groupe;
import coderlab.googe_form.repository.GroupeRepository;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@CrossOrigin(origins = "http://localhost:4200")
public class GroupeController {
    private final GroupeRepository groupeRepository;

    public GroupeController(GroupeRepository groupeRepository) {
        this.groupeRepository = groupeRepository;
    }

    @GetMapping("/groupes")
    public List<GroupeDTO> getGroupes() {
        return groupeRepository.findAll()
                .stream()
                .map(g -> {
                    GroupeDTO dto = new GroupeDTO();
                    dto.setId(g.getId());
                    dto.setGroupe(g.getGroupe());
                    return dto;
                })
                .toList();
    }

}
