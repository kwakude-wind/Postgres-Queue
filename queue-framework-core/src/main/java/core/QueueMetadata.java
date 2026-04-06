package core;

public record QueueMetadata<T extends BaseQueue>(T queue, QueueIdentifier queueIdentifier) { }
