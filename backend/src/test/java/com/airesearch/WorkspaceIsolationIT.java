package com.airesearch;

import static org.assertj.core.api.Assertions.assertThat;

import com.airesearch.dto.WorkspaceRequest;
import com.airesearch.dto.WorkspaceResponse;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;

class WorkspaceIsolationIT extends IntegrationTest {

    @Test
    void givesEveryVerifiedUserOneDefaultWorkspace() {
        Session user = newUser();
        signIn(user.tokens().user().email());

        assertThat(workspaces(user)).extracting(WorkspaceResponse::name).containsExactly("My workspace");
    }

    @Test
    void hidesAWorkspaceFromEveryoneElse() {
        Session owner = newUser();
        Session stranger = newUser();
        UUID workspaceId = workspaces(owner).getFirst().id();

        for (HttpMethod method : List.of(HttpMethod.GET, HttpMethod.DELETE)) {
            client.method(method)
                    .uri("/api/v1/workspaces/{id}", workspaceId)
                    .headers(headers -> headers.setBearerAuth(stranger.accessToken()))
                    .exchange()
                    .expectStatus()
                    .isNotFound();
        }
        client.patch()
                .uri("/api/v1/workspaces/{id}", workspaceId)
                .headers(headers -> headers.setBearerAuth(stranger.accessToken()))
                .body(new WorkspaceRequest("Taken over"))
                .exchange()
                .expectStatus()
                .isNotFound();
        assertThat(workspaces(stranger)).extracting(WorkspaceResponse::id).doesNotContain(workspaceId);
        assertThat(workspaces(owner)).extracting(WorkspaceResponse::name).containsExactly("My workspace");
    }

    @Test
    void letsTheOwnerCreateRenameAndDelete() {
        Session owner = newUser();
        var created = client.post()
                .uri("/api/v1/workspaces")
                .headers(headers -> headers.setBearerAuth(owner.accessToken()))
                .body(new WorkspaceRequest("Research"))
                .exchange()
                .expectStatus()
                .isCreated()
                .expectBody(WorkspaceResponse.class)
                .returnResult()
                .getResponseBody();

        client.patch()
                .uri("/api/v1/workspaces/{id}", created.id())
                .headers(headers -> headers.setBearerAuth(owner.accessToken()))
                .body(new WorkspaceRequest("Papers"))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.name")
                .isEqualTo("Papers");
        client.delete()
                .uri("/api/v1/workspaces/{id}", created.id())
                .headers(headers -> headers.setBearerAuth(owner.accessToken()))
                .exchange()
                .expectStatus()
                .isNoContent();

        assertThat(workspaces(owner)).hasSize(1);
    }

    private Session newUser() {
        String email = uniqueEmail();
        registerAndVerify(email);
        return signIn(email);
    }

    private List<WorkspaceResponse> workspaces(Session session) {
        return client.get()
                .uri("/api/v1/workspaces")
                .headers(headers -> headers.setBearerAuth(session.accessToken()))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(new ParameterizedTypeReference<List<WorkspaceResponse>>() {})
                .returnResult()
                .getResponseBody();
    }
}
