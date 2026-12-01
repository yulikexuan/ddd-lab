//: guru.ddd.collaboration.application.ProvisionedTenants.java

package guru.ddd.collaboration.application;


import org.jmolecules.architecture.hexagonal.PrimaryPort;


@PrimaryPort
public interface ProvisionedTenants {

    void register(String tenantId);

    boolean contains(String tenantId);

    int count();

}
