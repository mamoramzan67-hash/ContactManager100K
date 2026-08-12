package com.mamorzam.contactmanager

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var name: EditText; private lateinit var phone: EditText
    private lateinit var search: EditText; private lateinit var list: ListView
    private val contacts=mutableListOf<Pair<String,String>>()
    private val request=registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { loadContacts() }
    private val pick=registerForActivityResult(ActivityResultContracts.GetContent()){ uri -> uri?.let{ importVcf(it) } }
    private val create=registerForActivityResult(ActivityResultContracts.CreateDocument("text/vcard")){ uri -> uri?.let{ exportVcf(it) } }

    override fun onCreate(b: Bundle?){super.onCreate(b);setContentView(R.layout.activity_main)
        name=findViewById(R.id.name);phone=findViewById(R.id.phone);search=findViewById(R.id.search);list=findViewById(R.id.list)
        findViewById<Button>(R.id.save).setOnClickListener{saveContact()}
        findViewById<Button>(R.id.importVcf).setOnClickListener{pick.launch("text/vcard")}
        findViewById<Button>(R.id.exportVcf).setOnClickListener{create.launch("contacts_100k.vcf")}
        search.setOnEditorActionListener{_,_,_->loadContacts();true}
        request.launch(arrayOf(Manifest.permission.READ_CONTACTS,Manifest.permission.WRITE_CONTACTS))
    }
    private fun loadContacts(){
        if(checkSelfPermission(Manifest.permission.READ_CONTACTS)!=PackageManager.PERMISSION_GRANTED)return
        contacts.clear()
        val cur=contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,ContactsContract.CommonDataKinds.Phone.NUMBER),null,null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME+" ASC")
        cur?.use{while(it.moveToNext()){val n=it.getString(0)?:"";val p=it.getString(1)?:"";if((n+" "+p).contains(search.text.toString(),true))contacts.add(n to p)}}
        findViewById<TextView>(R.id.count).text="${contacts.size} contacts shown"
        list.adapter=ArrayAdapter(this,android.R.layout.simple_list_item_2,contacts.map{"${it.first}\n${it.second}"})
    }
    private fun saveContact(){
        val n=name.text.toString().trim();val p=phone.text.toString().trim()
        if(n.isEmpty()||p.isEmpty()){Toast.makeText(this,"Name and number required",Toast.LENGTH_SHORT).show();return}
        val ops=android.content.ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
            .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE,null).withValue(ContactsContract.RawContacts.ACCOUNT_NAME,null).build()
        val values=ArrayList<android.content.ContentProviderOperation>();values.add(ops)
        values.add(android.content.ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI).withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID,0).withValue(ContactsContract.Data.MIMETYPE,ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE).withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME,n).build())
        values.add(android.content.ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI).withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID,0).withValue(ContactsContract.Data.MIMETYPE,ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE).withValue(ContactsContract.CommonDataKinds.Phone.NUMBER,p).build())
        contentResolver.applyBatch(ContactsContract.AUTHORITY,values);name.text.clear();phone.text.clear();loadContacts()
    }
    private fun importVcf(uri:Uri){Toast.makeText(this,"VCF selected — parser integration is next step",Toast.LENGTH_LONG).show()}
    private fun exportVcf(uri:Uri){contentResolver.openOutputStream(uri)?.bufferedWriter()?.use{out->contacts.forEach{out.write("BEGIN:VCARD\nVERSION:3.0\nFN:${it.first}\nTEL:${it.second}\nEND:VCARD\n")}}}
}
