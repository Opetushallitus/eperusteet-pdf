package fi.vm.sade.eperusteet.pdf.dto.eperusteet.tuva;

import fi.vm.sade.eperusteet.pdf.dto.common.LokalisoituTekstiDto;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class KoulutuksenOsaTavoiteRyhmaDto {
    private Long id;
    private LokalisoituTekstiDto otsikko;
    private List<LokalisoituTekstiDto> tavoitteet;
}
