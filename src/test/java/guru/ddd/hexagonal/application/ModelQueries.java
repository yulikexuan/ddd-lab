//: guru.ddd.hexagonal.application.ModelQueries.java

package guru.ddd.hexagonal.application;


import guru.ddd.hexagonal.domain.model.Model;
import org.jmolecules.architecture.hexagonal.PrimaryPort;


@PrimaryPort
public interface ModelQueries {

    Model model();

}
