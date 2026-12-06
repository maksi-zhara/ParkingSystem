package ru.vsu.parking.security;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import static org.junit.jupiter.api.Assertions.*;
class IterationBoundaryFilterTest {
 @Test void blocksLaterFeaturesEvenForDirectRequests() throws Exception {
   for(String path : new String[]{"/api/reservations", "/api/reservations/my/active", "/api/admin/users/00000000-0000-0000-0000-000000000001/reservations", "/api/parking/levels/00000000-0000-0000-0000-000000000001/availability", "/api/admin/parking-layout-elements/00000000-0000-0000-0000-000000000001"}) {
     var request=new MockHttpServletRequest("POST",path); request.setServletPath(path);
     var response=new MockHttpServletResponse();
     new IterationBoundaryFilter().doFilter(request,response,(req,res)->fail("Blocked endpoint reached application"));
     assertEquals(404,response.getStatus());
   }
 }
 @Test void allowsInfrastructureButNotDeletion() {
   assertTrue(IterationBoundaryFilter.allowed("GET","/api/admin/parking-lots"));
   assertTrue(IterationBoundaryFilter.allowed("POST","/api/admin/parking-lots"));
   assertFalse(IterationBoundaryFilter.allowed("DELETE","/api/admin/parking-lots/00000000-0000-0000-0000-000000000001"));
 }
 @Test void authenticationAndVehiclesMatchIteration() {
   assertEquals(false,IterationBoundaryFilter.allowed("POST","/api/auth/login"));
   assertEquals(false,IterationBoundaryFilter.allowed("POST","/api/auth/register"));
   assertEquals(false,IterationBoundaryFilter.allowed("GET","/api/vehicles"));
   assertEquals(false,IterationBoundaryFilter.allowed("PUT","/api/admin/users/00000000-0000-0000-0000-000000000001/parking-lots"));
 }
}
