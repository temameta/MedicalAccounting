package com.househelp.medicalaccounting;

import com.househelp.medicalaccounting.inventory.domain.InventoryItemRepository;
import com.househelp.medicalaccounting.medication.domain.MedicationRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class MedicalAccountingApiIntegrationTest {

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InventoryItemRepository inventoryItemRepository;

    @Autowired
    private MedicationRepository medicationRepository;

    @BeforeEach
    void cleanDatabase() {
        inventoryItemRepository.deleteAllInBatch();
        medicationRepository.deleteAllInBatch();
    }

    @Test
    void exposesOpenApiDescriptionAndHealthEndpoint() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists())
                .andExpect(jsonPath("$.paths['/api/v1/medications']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/inventory']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/inventory'].get.tags[0]").value("Домашняя аптечка"))
                .andExpect(jsonPath("$.paths['/api/v1/inventory'].get.parameters[*].name")
                        .value(org.hamcrest.Matchers.hasItems("page", "size", "sort")));

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void createsMedicationsAndDerivesStockUnitFromFormAndPackaging() throws Exception {
        UUID tablets = createMedication("Парацетамол", List.of("Парацетамол"), "500 мг", "TABLET", "BLISTER");
        UUID sachets = createMedication("Смекта", List.of("Смектит диоктаэдрический"), "3 г", "POWDER", "SACHET");
        UUID powderInJar = createMedication("Аскорбиновая кислота", List.of("Аскорбиновая кислота"), "100 г", "POWDER", "JAR");
        UUID syrup = createMedication("Амброксол", List.of("Амброксол"), "15 мг/5 мл", "SYRUP", "BOTTLE");

        mockMvc.perform(get("/api/v1/medications/{id}", tablets))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockUnit").value("TABLET"))
                .andExpect(jsonPath("$.formDisplayName").value("таблетки"))
                .andExpect(jsonPath("$.packagingDisplayName").value("блистер"));

        mockMvc.perform(get("/api/v1/medications/{id}", sachets))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockUnit").value("SACHET"))
                .andExpect(jsonPath("$.packaging").value("SACHET"))
                .andExpect(jsonPath("$.packagingDisplayName").value("пакетик"));

        mockMvc.perform(get("/api/v1/medications/{id}", powderInJar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockUnit").value("GRAM"))
                .andExpect(jsonPath("$.packagingDisplayName").value("баночка"));

        mockMvc.perform(get("/api/v1/medications/{id}", syrup))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockUnit").value("MILLILITER"));
    }

    @Test
    void rejectsIncompatibleFormAndPackaging() throws Exception {
        String request = """
                {
                  "name": "Смекта",
                  "activeIngredients": ["Смектит диоктаэдрический"],
                  "dosage": "3 г",
                  "form": "POWDER",
                  "packaging": "BLISTER"
                }
                """;

        mockMvc.perform(post("/api/v1/medications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(
                        org.hamcrest.Matchers.containsString("несовместима")));
    }

    @Test
    void supportsFullInventoryLifecycleForSachets() throws Exception {
        UUID medicationId = createMedication(
                "Смекта", List.of("Смектит диоктаэдрический"), "3 г", "POWDER", "SACHET");

        UUID itemId = createInventoryItem(medicationId, "10");

        mockMvc.perform(get("/api/v1/inventory/{id}", itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(10))
                .andExpect(jsonPath("$.unit").value("SACHET"))
                .andExpect(jsonPath("$.medication.name").value("Смекта"));

        mockMvc.perform(post("/api/v1/inventory/{id}/decrement", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(7));

        mockMvc.perform(post("/api/v1/inventory/{id}/decrement", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 8}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        org.hamcrest.Matchers.containsString("Недостаточно лекарства")));

        mockMvc.perform(post("/api/v1/inventory/{id}/decrement", itemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 1.5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(
                        org.hamcrest.Matchers.containsString("целым числом")));

        mockMvc.perform(get("/api/v1/inventory").param("inStock", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].quantity").value(7));

        mockMvc.perform(delete("/api/v1/inventory/{id}", itemId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/inventory/{id}", itemId))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/inventory"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void decrementsLiquidsInMillilitersAndPowderInJarInGrams() throws Exception {
        UUID syrupId = createMedication("Амброксол", List.of("Амброксол"), "15 мг/5 мл", "SYRUP", "BOTTLE");
        UUID powderId = createMedication("Аскорбиновая кислота", List.of("Аскорбиновая кислота"), "100 г", "POWDER", "JAR");

        UUID syrupItem = createInventoryItem(syrupId, "100.5");
        UUID powderItem = createInventoryItem(powderId, "50");

        mockMvc.perform(post("/api/v1/inventory/{id}/decrement", syrupItem)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 20.25}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(80.25))
                .andExpect(jsonPath("$.unit").value("MILLILITER"));

        mockMvc.perform(post("/api/v1/inventory/{id}/decrement", powderItem)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 12.5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(37.5))
                .andExpect(jsonPath("$.unit").value("GRAM"));
    }

    @Test
    void searchesInventoryByMedicationNameAndActiveIngredient() throws Exception {
        UUID paracetamol = createMedication("Парацетамол", List.of("Парацетамол"), "500 мг", "TABLET", "BLISTER");
        UUID nurofen = createMedication("Нурофен", List.of("Ибупрофен"), "200 мг", "TABLET", "BLISTER");
        createInventoryItem(paracetamol, "5");
        createInventoryItem(nurofen, "8");

        mockMvc.perform(get("/api/v1/inventory").param("search", "парацетамол"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].medication.name").value("Парацетамол"));

        mockMvc.perform(get("/api/v1/inventory").param("search", "ИБУПРОФЕН"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].medication.name").value("Нурофен"));

        mockMvc.perform(get("/api/v1/inventory").param("activeIngredient", "ибупрофен"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].medication.name").value("Нурофен"));

        mockMvc.perform(get("/api/v1/inventory").param("name", "нуро"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].medication.name").value("Нурофен"));

        mockMvc.perform(get("/api/v1/medications").param("activeIngredient", "ибупрофен"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Нурофен"));
    }

    @Test
    void filtersSortsAndPaginatesInventory() throws Exception {
        UUID analgin = createMedication("Анальгин", List.of("Метамизол натрия"), "500 мг", "TABLET", "BLISTER");
        UUID bromhexine = createMedication("Бромгексин", List.of("Бромгексин"), "8 мг", "TABLET", "BLISTER");
        UUID validol = createMedication("Валидол", List.of("Левоментол"), "60 мг", "TABLET", "BLISTER");
        UUID smecta = createMedication("Смекта", List.of("Смектит диоктаэдрический"), "3 г", "POWDER", "SACHET");

        createInventoryItem(analgin, "5");
        createInventoryItem(bromhexine, "20");
        UUID validolItem = createInventoryItem(validol, "1");
        createInventoryItem(smecta, "10");

        mockMvc.perform(post("/api/v1/inventory/{id}/decrement", validolItem)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(0));

        mockMvc.perform(get("/api/v1/inventory")
                        .param("inStock", "true")
                        .param("sort", "quantity,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[0].medication.name").value("Бромгексин"))
                .andExpect(jsonPath("$.content[1].medication.name").value("Смекта"))
                .andExpect(jsonPath("$.content[2].medication.name").value("Анальгин"));

        mockMvc.perform(get("/api/v1/inventory")
                        .param("form", "TABLET")
                        .param("inStock", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/api/v1/inventory").param("packaging", "SACHET"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].medication.name").value("Смекта"));

        mockMvc.perform(get("/api/v1/inventory")
                        .param("minQuantity", "5")
                        .param("maxQuantity", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/api/v1/inventory")
                        .param("page", "1")
                        .param("size", "2")
                        .param("sort", "name,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].medication.name").value("Валидол"))
                .andExpect(jsonPath("$.content[1].medication.name").value("Смекта"));

        mockMvc.perform(get("/api/v1/inventory").param("sort", "unknown,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(
                        org.hamcrest.Matchers.containsString("не поддерживается")));

        mockMvc.perform(get("/api/v1/inventory").param("sort", "name,sideways"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").exists());

        mockMvc.perform(get("/api/v1/inventory").param("size", "101"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void protectsMedicationThatIsUsedInInventory() throws Exception {
        UUID medicationId = createMedication("Парацетамол", List.of("Парацетамол"), "500 мг", "TABLET", "BLISTER");
        createInventoryItem(medicationId, "10");

        String changedForm = """
                {
                  "name": "Парацетамол",
                  "activeIngredients": ["Парацетамол"],
                  "dosage": "500 мг",
                  "form": "CAPSULE",
                  "packaging": "BLISTER"
                }
                """;

        mockMvc.perform(put("/api/v1/medications/{id}", medicationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(changedForm.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/v1/medications/{id}", medicationId))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/v1/medications/{id}", medicationId).param("cascade", "true"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/medications/{id}", medicationId))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/inventory"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void allowsRenamingMedicationWithoutChangingItsUnit() throws Exception {
        UUID medicationId = createMedication("Парацетамол", List.of("Парацетамол"), "500 мг", "TABLET", "BLISTER");
        createInventoryItem(medicationId, "10");

        String renamed = """
                {
                  "name": "Парацетамол детский",
                  "activeIngredients": ["Парацетамол"],
                  "dosage": "500 мг",
                  "form": "TABLET",
                  "packaging": "BLISTER"
                }
                """;

        mockMvc.perform(put("/api/v1/medications/{id}", medicationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(renamed.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Парацетамол детский"))
                .andExpect(jsonPath("$.stockUnit").value("TABLET"));
    }

    @Test
    void returnsValidationAndNotFoundErrors() throws Exception {
        String invalidMedication = """
                {
                  "name": " ",
                  "activeIngredients": [],
                  "dosage": "",
                  "form": null,
                  "packaging": null
                }
                """;

        mockMvc.perform(post("/api/v1/medications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidMedication.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Ошибка валидации"))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.activeIngredients").exists());

        UUID medicationId = createMedication(
                "Смекта", List.of("Смектит диоктаэдрический"), "3 г", "POWDER", "SACHET");

        mockMvc.perform(post("/api/v1/inventory")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(("{\"medicationId\":\"" + medicationId + "\",\"quantity\": 0}")
                                .getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/inventory")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(("{\"medicationId\":\"" + UUID.randomUUID() + "\",\"quantity\": 1}")
                                .getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Не найдено"));

        mockMvc.perform(get("/api/v1/inventory/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    private UUID createMedication(String name,
                                  List<String> activeIngredients,
                                  String dosage,
                                  String form,
                                  String packaging) throws Exception {
        String request = """
                {
                  "name": "%s",
                  "activeIngredients": %s,
                  "dosage": "%s",
                  "form": "%s",
                  "packaging": "%s"
                }
                """.formatted(name, jsonStringArray(activeIngredients), dosage, form, packaging);

        MvcResult result = mockMvc.perform(post("/api/v1/medications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isCreated())
                .andReturn();

        return UUID.fromString(JsonPath.read(responseBody(result), "$.id"));
    }

    private UUID createInventoryItem(UUID medicationId, String quantity) throws Exception {
        String request = """
                {"medicationId": "%s", "quantity": %s}
                """.formatted(medicationId, quantity);

        MvcResult result = mockMvc.perform(post("/api/v1/inventory")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isCreated())
                .andReturn();

        return UUID.fromString(JsonPath.read(responseBody(result), "$.id"));
    }

    private String responseBody(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private String jsonStringArray(List<String> values) {
        return values.stream()
                .map(value -> "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"")
                .collect(Collectors.joining(",", "[", "]"));
    }
}
