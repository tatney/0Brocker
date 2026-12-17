package com.homeapp

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.homeapp.db.HomeAppDatabase
import com.homeapp.data.database.SeedData
import com.homeapp.data.repository.AuthRepositoryImpl
import com.homeapp.data.model.AuthState
import com.homeapp.data.cloud.ServicePhoto
import com.homeapp.features.profile.ProfilePlatform
import com.homeapp.features.profile.ProfileValidation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import kotlin.test.*

class AccountProfileTest {
    private fun db(): HomeAppDatabase {
        val driver=JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY);HomeAppDatabase.Schema.create(driver)
        return HomeAppDatabase(driver).also {SeedData.seed(it);SeedData.ensureTestAccount(it)}
    }
    @Test fun registrationPersistsLocallyAndRejectsDuplicateUsername()=runBlocking {
        val db=db();val repo=AuthRepositoryImpl(db)
        val details=com.homeapp.features.auth.RegistrationDetails("Alice","Example","alice_qa","1998-01-02","Female",listOf("Kampala"))
        repo.signUp("registration@example.invalid","Password123!",details).getOrThrow()
        val user=(repo.observeSession().first() as AuthState.SignedIn).user
        assertEquals("Alice Example",user.fullName)
        val stored=db.homeAppDatabaseQueries.settingByKey("personal:"+user.id).executeAsOne()
        assertTrue(stored.contains("Kampala"));assertTrue(stored.contains("alice_qa"))
        repo.signOut()
        assertTrue(repo.signUp("other@example.invalid","Password123!",details.copy(username="ALICE_QA")).isFailure)
    }
    @Test fun editsPersistAndNeverChangeAnotherAccount()=runBlocking {
        val db=db();val original=db.homeAppDatabaseQueries.selectAllUsers().executeAsList().first()
        val repo=AuthRepositoryImpl(db);repo.signUp("profile@example.invalid","MyPassword123!").getOrThrow();repo.completeOnboarding("New Person","??")
        repo.updateProfile("  Updated Person ","+256 700 123456").getOrThrow()
        val state=AuthRepositoryImpl(db).observeSession().first() as AuthState.SignedIn
        assertEquals("Updated Person",state.user.fullName);assertEquals("+256 700 123456",state.user.phone)
        assertEquals(original,db.homeAppDatabaseQueries.selectAllUsers().executeAsList().first {it.id==original.id})
        assertTrue(repo.updateProfile("x","invalid").isFailure)
        assertEquals("Updated Person",(repo.observeSession().first() as AuthState.SignedIn).user.fullName)
    }
    @Test fun photoAndIdentityArePrivateScopedAndPending()=runBlocking {
        val db=db();val repo=AuthRepositoryImpl(db);repo.signUp("private@example.invalid","MyPassword123!").getOrThrow();repo.completeOnboarding("Private Person","??")
        val id=(repo.observeSession().first() as AuthState.SignedIn).user.id
        val originalPhoto=ProfilePlatform.savePhoto;val originalNin=ProfilePlatform.saveNin
        try {
            var secured="";ProfilePlatform.saveNin={owner,nin->assertEquals(id,owner);secured=nin}
            ProfilePlatform.savePhoto={owner,_->assertEquals(id,owner);"/private/profile.jpg"}
            repo.updatePhoto(ServicePhoto("photo","image/jpeg",byteArrayOf(1,2,3))).getOrThrow()
            repo.submitIdentity("cm123456789012").getOrThrow()
            val user=(AuthRepositoryImpl(db).observeSession().first() as AuthState.SignedIn).user
            assertEquals("CM123456789012",secured);assertEquals("9012",user.ninLast4);assertEquals("PREVIEW_PENDING",user.identityStatus)
            assertEquals("/private/profile.jpg",user.photoUrl)
            val row=db.homeAppDatabaseQueries.profileDetails(id).executeAsOne()
            assertFalse(row.toString().contains(secured));assertNull(db.homeAppDatabaseQueries.profileDetails(1).executeAsOneOrNull())
            assertTrue(repo.updatePhoto(ServicePhoto("bad","image/svg+xml",byteArrayOf(1))).isFailure)
            assertTrue(repo.submitIdentity("not-valid").isFailure)
        } finally {ProfilePlatform.savePhoto=originalPhoto;ProfilePlatform.saveNin=originalNin}
    }
    @Test fun deletionRequiresPasswordRemovesOwnedDataAndPreventsFixtureRecreation()=runBlocking {
        val db=db();val q=db.homeAppDatabaseQueries;val repo=AuthRepositoryImpl(db)
        repo.signIn(com.homeapp.data.PreviewTestAccount.EMAIL,com.homeapp.data.PreviewTestAccount.PASSWORD).getOrThrow()
        val user=(repo.observeSession().first() as AuthState.SignedIn).user
        q.insertResidentNote(user.id,"REMINDER","Private note","Private details")
        q.saveWorkspace(user.id,"CUSTOMER",0,0)
        q.saveSetting("personal:"+user.id,"private-profile-and-addresses")
        q.saveSetting("personal:1","other-account-details")
        q.insertPropertyOwner(1,user.id,"Test User",1)
        val otherProperty=q.selectAllProperties().executeAsList().first{it.id!=1L}
        assertTrue(repo.deleteAccount("wrong").isFailure);assertNotNull(q.selectUserByEmail(user.email).executeAsOneOrNull())
        repo.deleteAccount(com.homeapp.data.PreviewTestAccount.PASSWORD).getOrThrow()
        assertEquals(AuthState.SignedOut,repo.observeSession().first());assertNull(q.selectUserByEmail(user.email).executeAsOneOrNull())
        assertTrue(q.selectResidentNotes(user.id).executeAsList().isEmpty())
        assertNull(q.settingByKey("personal:"+user.id).executeAsOneOrNull())
        assertEquals("other-account-details",q.settingByKey("personal:1").executeAsOne())
        assertFalse(q.selectAllProperties().executeAsList().any{it.id==1L})
        assertTrue(q.selectAllProperties().executeAsList().any{it.id==otherProperty.id})
        SeedData.ensureTestAccount(db);assertNull(q.selectUserByEmail(user.email).executeAsOneOrNull())
        assertNotNull(q.selectUserByEmail("arjun@homeapp.in").executeAsOneOrNull());Unit
    }
    @Test fun migrationPreservesExistingAccountsAndBalances() {
        val driver=JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY);HomeAppDatabase.Schema.create(driver);val db=HomeAppDatabase(driver);SeedData.seed(db)
        val users=db.homeAppDatabaseQueries.selectAllUsers().executeAsList();val wallet=db.homeAppDatabaseQueries.walletById(1).executeAsOne()
        driver.execute(null,"DROP TABLE app_settings",0);driver.execute(null,"DROP TABLE account_profile_details",0);driver.execute(null,"DROP TABLE deleted_preview_accounts",0)
        HomeAppDatabase.Schema.migrate(driver,13,14)
        assertEquals(users,db.homeAppDatabaseQueries.selectAllUsers().executeAsList());assertEquals(wallet,db.homeAppDatabaseQueries.walletById(1).executeAsOne())
        db.homeAppDatabaseQueries.saveSetting("theme","DARK");assertEquals("DARK",db.homeAppDatabaseQueries.settingByKey("theme").executeAsOne())
    }
    @Test fun ninValidationIsFormatOnlyAndRejectsInvalidInput() {
        assertEquals("CF123456789012",ProfileValidation.nin(" cf123456789012 "))
        assertFailsWith<IllegalArgumentException>{ProfileValidation.nin("CM123")}
        assertFailsWith<IllegalArgumentException>{ProfileValidation.nin("CM1234567890!2")}
    }
}
