package com.github.fpetrola.ooprot.workspace;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class ChangeSetTest {

    @Test
    void listaLosArchivosQueTocaRelativosAlWorkspaceEnOrden() {
        ChangeSet cambios = ChangeSet.empty()
                .writing(Path.of("src/main/java/a/B.java"), "class B {}")
                .deleting(Path.of("src/main/java/a/C.java"));

        assertThat(cambios.files()).containsExactly("src/main/java/a/B.java", "src/main/java/a/C.java");
        assertThat(cambios.isEmpty()).isFalse();
        assertThat(ChangeSet.empty().isEmpty()).isTrue();
    }

    @Test
    void esInmutable() {
        ChangeSet vacio = ChangeSet.empty();
        vacio.writing(Path.of("x/A.java"), "");

        assertThat(vacio.isEmpty()).isTrue();
    }

    @Test
    void sabeSiTodosSusArchivosQuedanDentroDeUnDirectorio() {
        Path dominio = Path.of("src/main/java/a");

        assertThat(ChangeSet.empty().writing(Path.of("src/main/java/a/B.java"), "").staysWithin(dominio)).isTrue();
        assertThat(ChangeSet.empty().writing(Path.of("src/main/java/a/../b/B.java"), "").staysWithin(dominio)).isFalse();
        assertThat(ChangeSet.empty().writing(Path.of("pom.xml"), "").staysWithin(dominio)).isFalse();
        assertThat(ChangeSet.empty().deleting(Path.of("/etc/passwd")).staysWithin(dominio)).isFalse();
    }

    @Test
    void unNuevoCambioSobreElMismoArchivoReemplazaAlAnterior() {
        ChangeSet cambios = ChangeSet.empty()
                .writing(Path.of("a/B.java"), "uno")
                .writing(Path.of("a/B.java"), "dos");

        assertThat(cambios.files()).containsExactly("a/B.java");
    }
}
