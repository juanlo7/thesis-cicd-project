package es.umu.fium.pds.flowboard;

import es.umu.fium.pds.flowboard.domain.ports.output.persistence.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class FlowBoardApplicationTests extends AbstractIntegrationTest {

	@MockitoBean
	private UserRepository userRepository;

	@Test
	void contextLoads() {
	}

}
