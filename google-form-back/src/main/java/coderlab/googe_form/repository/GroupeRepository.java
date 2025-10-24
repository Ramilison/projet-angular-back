package coderlab.googe_form.repository;

import coderlab.googe_form.model.Groupe;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface GroupeRepository extends JpaRepository<Groupe, UUID> {
}
