package tn.fst.autoecole1.controller;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Les controllers ne connaissent que les services et les DTO : ni entité, ni repository, ni logique. */
class ReglesControllersTest {

    private static final List<String> INTERDITS = List.of(
            "autoecole1.Entity", "autoecole1.repository", "EntityManager", "Mapper", "mapstruct",
            "CurrentUserService", "@Transactional", "Dto.de(", "if (", "catch (", ".stream()", "HashMap", "Map.of(");

    @Test
    void aucunControllerNeContientDeLogiqueNiDEntite() throws IOException {
        try (Stream<Path> fichiers = Files.list(Path.of("src/main/java/tn/fst/autoecole1/controller"))) {
            List<Path> controllers = fichiers.filter(f -> f.toString().endsWith(".java")).toList();
            assertThat(controllers).isNotEmpty();
            for (Path controller : controllers) {
                assertThat(Files.readString(controller)).as(controller.getFileName().toString())
                        .doesNotContain(INTERDITS);
            }
        }
    }
}
