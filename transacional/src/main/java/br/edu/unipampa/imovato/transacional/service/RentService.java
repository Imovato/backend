package br.edu.unipampa.imovato.transacional.service;

import br.edu.unipampa.imovato.transacional.response.RentResponse;

public interface RentService {


	RentResponse processCheckin(Long idReservation);

}
