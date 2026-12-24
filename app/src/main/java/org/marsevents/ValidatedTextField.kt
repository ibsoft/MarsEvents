package org.marsevents

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import org.marsevents.core.*

internal fun InputIssue.message():String = AppText.get(when(code){
 InputIssue.Code.REQUIRED->R.string.validation_required
 InputIssue.Code.NUMBER->R.string.validation_number
 InputIssue.Code.INTEGER->R.string.validation_integer
 InputIssue.Code.RANGE->R.string.validation_range
 InputIssue.Code.LENGTH->R.string.validation_length
 InputIssue.Code.ZONE->R.string.validation_zone
 InputIssue.Code.DATE->R.string.validation_date
 InputIssue.Code.YEARS->R.string.validation_years
 InputIssue.Code.UTC_TIME->R.string.validation_utc_time
 InputIssue.Code.LOCAL_TIME->R.string.validation_local_time
 InputIssue.Code.COVERAGE->R.string.validation_coverage
 InputIssue.Code.FUTURE->R.string.validation_future
 InputIssue.Code.DST_GAP->R.string.validation_dst_gap
 InputIssue.Code.DST_OVERLAP->R.string.validation_dst_overlap
 InputIssue.Code.ORDER->R.string.validation_order
 InputIssue.Code.SPAN->R.string.validation_span
 InputIssue.Code.REMINDER_PAST->R.string.validation_reminder_past
},*args.toTypedArray())

/** Errors appear after editing, leaving a field, or submitting, and clear as it is corrected. */
@Composable internal fun ValidatedTextField(
 value:String,onValueChange:(String)->Unit,modifier:Modifier=Modifier,
 enabled:Boolean=true,label:@Composable (()->Unit)?=null,singleLine:Boolean=false,
 minLines:Int=1,maxLines:Int=if(singleLine)1 else Int.MAX_VALUE,
 trailingIcon:@Composable (()->Unit)?=null,keyboardOptions:KeyboardOptions=KeyboardOptions.Default,
 isError:Boolean=false,showErrors:Boolean=false,maxLength:Int?=null,
 validation:(String)->InputIssue?={null}
){
 var edited by rememberSaveable{mutableStateOf(false)}
 var focusedOnce by remember{mutableStateOf(false)}
 var left by rememberSaveable{mutableStateOf(false)}
 val issue=validation(value) ?: maxLength?.let{FormInput.text(value,it)}
 val message=issue?.takeIf{showErrors||edited||left}?.message()
 OutlinedTextField(value,{edited=true;onValueChange(it)},
  modifier=modifier.onFocusChanged{if(it.isFocused)focusedOnce=true else if(focusedOnce)left=true}.then(if(message!=null)Modifier.semantics{error(message)}else Modifier),
  enabled=enabled,label=label,singleLine=singleLine,minLines=minLines,maxLines=maxLines,trailingIcon=trailingIcon,
  keyboardOptions=keyboardOptions,isError=isError||message!=null,
  supportingText=if(message==null)null else {{Text(message)}})
}
