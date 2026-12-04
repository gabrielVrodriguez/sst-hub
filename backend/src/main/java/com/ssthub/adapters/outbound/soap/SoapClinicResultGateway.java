package com.ssthub.adapters.outbound.soap;

import com.ssthub.adapters.outbound.soap.clinic.ClinicResultPortType;
import com.ssthub.adapters.outbound.soap.clinic.ExamResult;
import com.ssthub.adapters.outbound.soap.clinic.ResultStatus;
import com.ssthub.application.exam.ClinicInvalidResponseException;
import com.ssthub.application.exam.ClinicReferenceNotFoundException;
import com.ssthub.application.exam.ClinicResultGateway;
import com.ssthub.application.exam.ClinicResultLookup;
import com.ssthub.application.exam.ClinicUnavailableException;
import com.ssthub.domain.exam.ProfessionalConclusion;

import javax.enterprise.context.ApplicationScoped;
import javax.xml.bind.JAXBException;
import javax.xml.datatype.XMLGregorianCalendar;
import javax.xml.ws.WebServiceException;
import javax.xml.ws.soap.SOAPFaultException;
import java.time.Instant;
import java.util.logging.Logger;

/**
 * SOAP implementation of the clinic port and anti-corruption layer: generated contract types,
 * SOAP faults and transport errors never leave this class. Answers are validated before they are
 * trusted; anything unexpected becomes a {@code ClinicInvalidResponseException} so it can never
 * complete an exam. Log lines carry outcomes only, never references, payloads or hosts.
 */
@ApplicationScoped
public class SoapClinicResultGateway implements ClinicResultGateway {

    private static final Logger LOG = Logger.getLogger(SoapClinicResultGateway.class.getName());

    private final ClinicSoapClientFactory clientFactory;
    private volatile ClinicResultPortType port;

    /** Used by CDI. */
    public SoapClinicResultGateway() {
        this(new ClinicSoapClientFactory());
    }

    SoapClinicResultGateway(ClinicSoapClientFactory clientFactory) {
        this.clientFactory = clientFactory;
    }

    @Override
    public ClinicResultLookup fetchResult(String clinicReference) {
        ExamResult answer;
        try {
            answer = port().getExamResult(clinicReference);
        } catch (com.ssthub.adapters.outbound.soap.clinic.ClinicReferenceNotFoundException fault) {
            LOG.info("Clinic answered: reference not found");
            throw new ClinicReferenceNotFoundException();
        } catch (SOAPFaultException fault) {
            LOG.warning("Clinic answered with an undeclared SOAP fault");
            throw new ClinicInvalidResponseException("falha SOAP não prevista no contrato");
        } catch (WebServiceException transport) {
            if (hasCause(transport, JAXBException.class)) {
                LOG.warning("Clinic answer could not be parsed");
                throw new ClinicInvalidResponseException("resposta fora do contrato");
            }
            String cause = rootCauseName(transport);
            LOG.warning("Clinic unavailable: " + cause);
            throw new ClinicUnavailableException(cause);
        }
        return validate(clinicReference, answer);
    }

    /** Only well-formed answers for the requested reference are accepted. */
    static ClinicResultLookup validate(String requestedReference, ExamResult answer) {
        if (answer == null) {
            throw new ClinicInvalidResponseException("resposta vazia");
        }
        if (answer.getExternalReference() == null || !answer.getExternalReference().equalsIgnoreCase(requestedReference)) {
            throw new ClinicInvalidResponseException("referência da resposta diferente da solicitada");
        }
        if (answer.getResultStatus() == null) {
            throw new ClinicInvalidResponseException("status de resultado desconhecido");
        }
        if (answer.getResultStatus() == ResultStatus.PENDING) {
            return ClinicResultLookup.pending();
        }
        if (answer.getProfessionalConclusion() == null) {
            throw new ClinicInvalidResponseException("resultado concluído sem conclusão profissional");
        }
        if (answer.getResultTimestamp() == null) {
            throw new ClinicInvalidResponseException("resultado concluído sem data do resultado");
        }
        if (answer.getProfessionalId() == null || answer.getProfessionalId().trim().isEmpty()) {
            throw new ClinicInvalidResponseException("resultado concluído sem identificação do profissional");
        }
        return ClinicResultLookup.completed(new com.ssthub.domain.exam.ExamResult(
                answer.getExternalReference(),
                ProfessionalConclusion.valueOf(answer.getProfessionalConclusion().name()),
                toInstant(answer.getResultTimestamp()),
                answer.getProfessionalId().trim()));
    }

    private static Instant toInstant(XMLGregorianCalendar value) {
        return value.toGregorianCalendar().toInstant();
    }

    private ClinicResultPortType port() {
        ClinicResultPortType current = port;
        if (current == null) {
            synchronized (this) {
                current = port;
                if (current == null) {
                    current = clientFactory.createPort();
                    port = current;
                }
            }
        }
        return current;
    }

    private static boolean hasCause(Throwable error, Class<? extends Throwable> type) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (type.isInstance(cause)) {
                return true;
            }
            if (cause.getCause() == cause) {
                break;
            }
        }
        return false;
    }

    private static String rootCauseName(Throwable error) {
        Throwable root = error;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root.getClass().getSimpleName();
    }
}
