//: guru.ddd.hexagonal.domain.model.ModelRepository.java

package guru.ddd.hexagonal.domain.model;


import org.jmolecules.architecture.hexagonal.SecondaryPort;


@SecondaryPort
public interface ModelRepository {

    void save(Model model);

}
