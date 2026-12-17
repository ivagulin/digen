package pdgf.common.events;

import java.io.Serializable;

public class GenerationEvent implements Serializable {
   private static final long serialVersionUID = -7617401392648709863L;
   private String eventName;
   private GenerationEvent.GenEvent event;

   public GenerationEvent(String eventName, GenerationEvent.GenEvent event) {
      this.eventName = eventName;
      this.event = event;
   }

   public GenerationEvent(String eventName) {
      this.eventName = eventName;
      this.event = GenerationEvent.GenEvent.UNKNOWN;
   }

   public GenerationEvent(GenerationEvent.GenEvent event) {
      this.eventName = event.name();
      this.event = event;
   }

   public String getEventName() {
      return this.eventName;
   }

   public GenerationEvent.GenEvent getEvent() {
      return this.event;
   }

   @Override
   public String toString() {
      return this.eventName + ":" + this.event.name();
   }

   public static enum GenEvent {
      NO_CONFIG_LOADED,
      SCHEMA_CONFIG_LOADED,
      GENERATION_CONFIGLOADED,
      INITIALIZATION_FINISHED,
      PARALLEL_INITIALIZATION_FINISHED,
      GENERATION_STARTED,
      GENERATION_PAUSED,
      GENERATION_FINISHED,
      GENERATION_ABORTED,
      UNKNOWN,
      PDGFQuit;
   }
}
