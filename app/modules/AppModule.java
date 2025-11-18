package modules;

import actors.SupervisorActor;
import com.google.inject.AbstractModule;
import play.libs.akka.AkkaGuiceSupport;

public class AppModule extends AbstractModule implements AkkaGuiceSupport {
    @Override
    protected void configure() {
        // Bind the SupervisorActor with a specific name
        bindActor(SupervisorActor.class, "supervisorActor");
    }
}
