package fi.vm.sade.eperusteet.pdf.dto.ylops.tpo.export;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class TpoSisaltoExportDto {
    /**
     * Taiteenalarakenteen juuri. Juuren lapset ovat taiteenaloja.
     */
    private SisaltoViiteExportDto sisalto;
}
