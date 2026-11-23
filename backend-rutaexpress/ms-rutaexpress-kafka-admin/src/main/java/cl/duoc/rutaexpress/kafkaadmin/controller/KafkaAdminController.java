package cl.duoc.rutaexpress.kafkaadmin.controller;

import cl.duoc.rutaexpress.kafkaadmin.dto.ConsumerGroupDetailsResponse;
import cl.duoc.rutaexpress.kafkaadmin.dto.ConsumerGroupSummaryResponse;
import cl.duoc.rutaexpress.kafkaadmin.dto.CreateTopicRequest;
import cl.duoc.rutaexpress.kafkaadmin.dto.TopicDetailsResponse;
import cl.duoc.rutaexpress.kafkaadmin.dto.TopicSummaryResponse;
import cl.duoc.rutaexpress.kafkaadmin.dto.UpdatePartitionsRequest;
import cl.duoc.rutaexpress.kafkaadmin.dto.UpdateTopicConfigRequest;
import cl.duoc.rutaexpress.kafkaadmin.service.KafkaAdminService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/kafka-admin")
public class KafkaAdminController {

    private static final String TOPIC_NAME_PATTERN = "^(?!\\.{1,2}$)[a-zA-Z0-9._-]+$";
    private static final String GROUP_ID_PATTERN = "^[a-zA-Z0-9._:-]+$";

    private final KafkaAdminService service;

    public KafkaAdminController(KafkaAdminService service) {
        this.service = service;
    }

    @GetMapping("/topics")
    public List<TopicSummaryResponse> listTopics() {
        return service.listTopics();
    }

    @GetMapping("/topics/{name}")
    public TopicDetailsResponse describeTopic(
            @PathVariable
            @Size(max = 249)
            @Pattern(regexp = TOPIC_NAME_PATTERN) String name) {
        return service.describeTopic(name);
    }

    @PostMapping("/topics")
    @ResponseStatus(HttpStatus.CREATED)
    public TopicDetailsResponse createTopic(@Valid @RequestBody CreateTopicRequest request) {
        return service.createTopic(request);
    }

    @PatchMapping("/topics/{name}/config")
    public TopicDetailsResponse updateTopicConfig(
            @PathVariable
            @Size(max = 249)
            @Pattern(regexp = TOPIC_NAME_PATTERN) String name,
            @Valid @RequestBody UpdateTopicConfigRequest request) {
        return service.updateTopicConfig(name, request);
    }

    @PatchMapping("/topics/{name}/partitions")
    public TopicDetailsResponse increasePartitions(
            @PathVariable
            @Size(max = 249)
            @Pattern(regexp = TOPIC_NAME_PATTERN) String name,
            @Valid @RequestBody UpdatePartitionsRequest request) {
        return service.increasePartitions(name, request);
    }

    @DeleteMapping("/topics/{name}")
    public Map<String, Object> deleteTopic(
            @PathVariable
            @Size(max = 249)
            @Pattern(regexp = TOPIC_NAME_PATTERN) String name) {
        return service.deleteTopic(name);
    }

    @GetMapping("/consumer-groups")
    public List<ConsumerGroupSummaryResponse> listConsumerGroups() {
        return service.listConsumerGroups();
    }

    @GetMapping("/consumer-groups/{groupId}")
    public ConsumerGroupDetailsResponse describeConsumerGroup(
            @PathVariable
            @NotBlank
            @Size(max = 255)
            @Pattern(regexp = GROUP_ID_PATTERN) String groupId) {
        return service.describeConsumerGroup(groupId);
    }
}
