/**
 * Copyright 2004 - 2021 anaptecs GmbH, Burgstr. 96, 72764 Reutlingen, Germany
 *
 * All rights reserved.
 */
package com.anaptecs.jeaf.fastlane.test.servlets;

import java.util.ArrayList;
import java.util.List;

import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import com.anaptecs.jeaf.core.api.ServiceObjectID;
import com.anaptecs.jeaf.fastlane.test.servlets.domain.Company;
import com.anaptecs.jeaf.fastlane.test.servlets.domain.Partner;
import com.anaptecs.jeaf.fastlane.test.servlets.domain.Person;
import com.anaptecs.jeaf.fastlane.test.servlets.domain.PostalAddress;

@Path("/api")
@Consumes(MediaType.APPLICATION_JSON)
@Produces({ MediaType.APPLICATION_JSON, MediaType.APPLICATION_XML })
public class RESTTestServiceResource {
  /**
   * {@link RESTTestService#getResource()}
   */
  @GET
  @Produces({ MediaType.TEXT_PLAIN })
  public Response getResource( ) {
    String lContent = "Hello from JEAF Fast Lane!";
    return Response.status(Response.Status.OK).entity(lContent).build();
  }

  @GET
  @Produces(MediaType.APPLICATION_JSON)
  @Path("objectID")
  public ServiceObjectID getObjectID( ) {
    return new ServiceObjectID("XYZ4711", 5);
  }

  @GET
  @Produces(MediaType.APPLICATION_JSON)
  @Path("partner")
  public List<Partner> getPartners( ) {
    PostalAddress lAddress = new PostalAddress();
    lAddress.setStreet("Ricard-Huch-Str.");
    lAddress.setHouseNumber("71");
    lAddress.setCity("Reutlingen");
    lAddress.setPostalCode(72760);

    Company lCompany = new Company();
    lCompany.setObjectID(123456);
    lCompany.setName("anaptecs GmbH");
    lCompany.addPostalAddress(lAddress);

    Person lDonald = new Person();
    lDonald.setObjectID(9876);
    lDonald.setFirstName("Donald");
    lDonald.setSurname("Duck");

    Partner lPartner = new Partner();
    lPartner.setObjectID(4711);

    List<Partner> lPartners = new ArrayList<>();
    lPartners.add(lDonald);
    lPartners.add(lCompany);
    lPartners.add(lPartner);
    lPartners.add(lDonald);

    return lPartners;
  }
}
