package pt.isec.a2024152576.cityfix

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import pt.isec.a2024152576.cityfix.utils.Validators

class ValidatorsTest {

    @Test
    fun requiredValidation() {
        assertNotNull(Validators.required(""))
        assertNotNull(Validators.required("   "))
        assertNull(Validators.required("texto"))
    }

    @Test
    fun emailValidation() {
        assertNotNull(Validators.email(""))
        assertNotNull(Validators.email("invalido"))
        assertNotNull(Validators.email("teste@"))
        assertNotNull(Validators.email("teste@dominio"))
        assertNull(Validators.email("cidadao@gmail.com"))
        assertNull(Validators.email("aluno@isec.pt"))
    }

    @Test
    fun operatorEmailValidation() {
        assertNotNull(Validators.operatorEmail(""))
        assertNotNull(Validators.operatorEmail("invalido"))
        assertNotNull(Validators.operatorEmail("operador@gmail.com"))
        assertNotNull(Validators.operatorEmail("operador@isec.pt"))
        assertNull(Validators.operatorEmail("operador@cm-coimbra.pt"))
        assertNull(Validators.operatorEmail("servicos.urbanos@cm-coimbra.pt"))
    }

    @Test
    fun phoneValidation() {
        assertNotNull(Validators.phone(""))
        assertNotNull(Validators.phone("12345678"))
        assertNotNull(Validators.phone("123456789"))
        assertNotNull(Validators.phone("91234567"))
        assertNotNull(Validators.phone("9123456789"))
        assertNull(Validators.phone("912345678"))
        assertNull(Validators.phone("+351912345678"))
        assertNull(Validators.phone("00351 912 345 678"))
        assertNull(Validators.phone("239800000"))
    }

    @Test
    fun passwordValidation() {
        assertNotNull(Validators.password(""))
        assertNotNull(Validators.password("1234567"))
        assertNull(Validators.password("12345678"))
        assertNull(Validators.password("Segredo!123"))
    }

    @Test
    fun nifValidation() {
        assertNotNull(Validators.nif(""))
        assertNotNull(Validators.nif("12345"))
        assertNotNull(Validators.nif("12345678A"))
        assertNotNull(Validators.nif("1234567890"))
        assertNotNull(Validators.nif("012345678"))
        assertNotNull(Validators.nif("123456780"))
        assertNull(Validators.nif("123456789"))
        assertNull(Validators.nif("501234560"))
    }
}
